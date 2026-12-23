package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * What the two render fixes did while models were baked: counted per model (the first bake of a model counts, a model
 * is baked once per blockstate rotation and again after ModernFix has dropped it from its cache), logged once the
 * models are loaded and again when a world is joined or left if the numbers grew. Client only.
 */
public final class RenderFixStats {
    private static final Logger LOGGER = LogManager.getLogger("sleepium/renderfix");

    /** indexes into a model's counter array */
    static final int ADDED = 0, OFF_PLANE = 1, STICKS_OUT = 2, WRONG_FACING = 3, DEGENERATE = 4, TRANSLUCENT = 5, FACES = 6;

    /** one bake of one model, on the thread that bakes it */
    static final class Bake {
        final String location;
        final int[] counts = new int[7];
        int translucent = -1;

        Bake(String location) {
            this.location = location;
        }
    }

    private static final ThreadLocal<Bake> CURRENT = new ThreadLocal<>();
    private static final Map<String, int[]> CULL_MODELS = new ConcurrentHashMap<>();
    private static final Map<String, String> CUTOUT_MODELS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, Integer> TEXTURES = new ConcurrentHashMap<>();
    private static volatile String lastLogged = "";

    private RenderFixStats() {
    }

    public static void begin(ResourceLocation location) {
        CURRENT.set(new Bake(location.toString()));
    }

    static Bake current() {
        return CURRENT.get();
    }

    public static void end() {
        Bake bake = CURRENT.get();
        CURRENT.remove();
        if (bake != null && bake.counts[FACES] > 0) CULL_MODELS.putIfAbsent(bake.location, bake.counts);
    }

    /** verdict is "converted" or the reason the model stays translucent */
    public static void cutoutVerdict(String model, String verdict) {
        CUTOUT_MODELS.putIfAbsent(model, verdict);
    }

    static Integer cachedTexture(ResourceLocation texture) {
        return TEXTURES.get(texture);
    }

    static void cacheTexture(ResourceLocation texture, int verdict) {
        TEXTURES.put(texture, verdict);
    }

    /** a resource reload starts: models and textures are read again */
    public static void reset() {
        CULL_MODELS.clear();
        CUTOUT_MODELS.clear();
        TEXTURES.clear();
        lastLogged = "";
    }

    public static void log(String when) {
        long faces = 0, added = 0, off = 0, out = 0, facing = 0, degenerate = 0, translucent = 0;
        int changed = 0;
        for (int[] c : CULL_MODELS.values()) {
            faces += c[FACES];
            added += c[ADDED];
            off += c[OFF_PLANE];
            out += c[STICKS_OUT];
            facing += c[WRONG_FACING];
            degenerate += c[DEGENERATE];
            translucent += c[TRANSLUCENT];
            if (c[ADDED] > 0) changed++;
        }
        int converted = 0;
        Map<String, Integer> kept = new TreeMap<>();
        for (String verdict : CUTOUT_MODELS.values()) {
            if (verdict.equals("converted")) converted++;
            else kept.merge(verdict, 1, Integer::sum);
        }
        String line = "cullface " + (CompatConfig.renderfixCullBoundaryFaces ? "on" : "off") + ": " + changed + " of " + CULL_MODELS.size()
            + " baked mod models gained a cullface on " + added + " of " + faces + " faces without one (kept: not on the block boundary "
            + off + ", sticks out of the block " + out + ", faces inward " + facing + ", no area " + degenerate
            + ", translucent model " + translucent + "); cutout " + (CompatConfig.renderfixCutoutBinaryAlpha ? "on" : "off") + ": " + converted
            + " translucent models now cutout_mipped, " + CUTOUT_MODELS.size() + " seen" + (kept.isEmpty() ? "" : ", kept " + kept)
            + ", " + TEXTURES.size() + " textures checked";
        if (!line.equals(lastLogged)) {
            lastLogged = line;
            LOGGER.info("{}: {}", when, line);
        }
    }
}
