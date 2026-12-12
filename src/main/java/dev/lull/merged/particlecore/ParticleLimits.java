package dev.lull.merged.particlecore;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.fml.loading.LoadingModList;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The particle limits (config/sleepium.properties or -D, read at start):
 * lab.merged.particlecore.distance - particles beyond render distance times this are not built (1.0)
 * lab.merged.particlecore.max - particles kept per render type, the oldest dropped (16384, vanilla's)
 * lab.merged.particlecore.types - chances per particle type, "minecraft:smoke=0.5,minecraft:rain=0" ("*=0": none at all)
 * lab.merged.particlecore.reduceAll, .reduceDecreased - chance to treat "All" as "Decreased", "Decreased" as "Minimal" (0)
 * lab.merged.particlecore.potion - whose potion swirls are not made: "all", or any of "mobs,self,others" (empty)
 */
public final class ParticleLimits {
    public static final boolean ON = Boolean.getBoolean("lab.merged.particlecore")
            && (LoadingModList.get() == null || LoadingModList.get().getModFileById("particle_core") == null);
    public static final int VANILLA_MAX = 16384;
    public static final int MAX = Math.max(1, Integer.getInteger("lab.merged.particlecore.max", VANILLA_MAX));
    private static final double DISTANCE = number("lab.merged.particlecore.distance", 1.0);
    public static final double REDUCE_ALL = number("lab.merged.particlecore.reduceAll", 0.0);
    public static final double REDUCE_DECREASED = number("lab.merged.particlecore.reduceDecreased", 0.0);
    private static final Map<String, Double> TYPES = types(System.getProperty("lab.merged.particlecore.types", ""));
    private static final Set<String> POTION = Set.of(System.getProperty("lab.merged.particlecore.potion", "").trim().split("\\s*,\\s*"));

    private ParticleLimits() {}

    private static double number(String key, double byDefault) {
        try {
            return Double.parseDouble(System.getProperty(key, Double.toString(byDefault)).trim());
        } catch (NumberFormatException e) {
            System.out.println("[sleep/particles] " + key + " is not a number: " + e.getMessage());
            return byDefault;
        }
    }

    private static Map<String, Double> types(String list) {
        Map<String, Double> chances = new HashMap<>();
        for (String entry : list.split(",")) {
            int eq = entry.indexOf('=');
            if (eq < 0) continue;
            try {
                chances.put(entry.substring(0, eq).trim(), Double.parseDouble(entry.substring(eq + 1).trim()));
            } catch (NumberFormatException e) {
                System.out.println("[sleep/particles] ignored entry '" + entry + "'");
            }
        }
        return chances;
    }

    /** whether a new particle of this type is left out by the type chances */
    public static boolean dropped(ParticleOptions options) {
        if (TYPES.isEmpty()) return false;
        Double chance = TYPES.get(String.valueOf(BuiltInRegistries.PARTICLE_TYPE.getKey(options.getType())));
        if (chance == null) chance = TYPES.get("*");
        return chance != null && ThreadLocalRandom.current().nextDouble() >= chance;
    }

    /** whether this owner's potion swirls are left out: "mobs", "self" or "others" */
    public static boolean noSwirls(String owner) {
        return POTION.contains("all") || POTION.contains(owner);
    }

    /** whether a particle at this place is beyond the build distance */
    public static boolean farAway(double x, double y, double z, Camera camera) {
        double reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0 * DISTANCE;
        double dx = x - camera.getPosition().x, dy = y - camera.getPosition().y, dz = z - camera.getPosition().z;
        return dx * dx + dy * dy + dz * dz > reach * reach;
    }
}
