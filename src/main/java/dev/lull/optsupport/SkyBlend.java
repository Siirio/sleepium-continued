package dev.lull.optsupport;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.CubicSampler;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The sky and fog colour are a weighted blend of 216 biome lookups around the camera, taken every frame. Where all 216
 * give one colour, that colour is the blend, whatever the weights: it is then asked for once. Which place is of one
 * colour is remembered until the camera leaves its cell, the chunk data changes, or a second passes. At a biome border
 * the blend is the game's own. The colour itself is read every time, so day time and weather show at once.
 * <p>
 * The idea of not blending every frame is from BadOptimizations (ISC); that one keeps the finished colour for some ticks.
 * One instance per caller; render thread only.
 */
public final class SkyBlend {
    /** with -Dsleep.skyblend.check=true every shortcut is also blended in full, and the largest difference is logged */
    private static final boolean CHECK = Boolean.getBoolean("sleep.skyblend.check");
    private static long shortcuts, blends;
    private static double worst;

    private ClientLevel level;
    private int x, y, z, epoch;
    private long second;
    private boolean oneColour;

    public Vec3 sample(ClientLevel world, Vec3 at, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original) {
        // without the biome memo nothing says when the chunk data changed
        if (!(world instanceof BiomeMemo memo) || !RenderSystem.isOnRenderThread()) return original.call(at, fetcher);
        int cellX = Mth.floor(at.x), cellY = Mth.floor(at.y), cellZ = Mth.floor(at.z), now = memo.sleep$biomeEpoch();
        long time = world.getGameTime() / 20;
        if (level == world && x == cellX && y == cellY && z == cellZ && epoch == now && second == time) {
            if (!oneColour) return original.call(at, fetcher);
            Vec3 colour = fetcher.fetch(cellX, cellY, cellZ);
            if (CHECK) check(colour, original.call(at, fetcher));
            return colour;
        }
        Vec3[] first = new Vec3[1];
        boolean[] same = {true};
        CubicSampler.Vec3Fetcher watching = (i, j, k) -> {
            Vec3 colour = fetcher.fetch(i, j, k);
            if (first[0] == null) first[0] = colour;
            else if (!first[0].equals(colour)) same[0] = false;
            return colour;
        };
        Vec3 blended = original.call(at, watching);
        level = world;
        x = cellX;
        y = cellY;
        z = cellZ;
        epoch = now;
        second = time;
        oneColour = same[0];
        blends++;
        return blended;
    }

    private static void check(Vec3 shortcut, Vec3 full) {
        worst = Math.max(worst, Math.max(Math.abs(shortcut.x - full.x),
                Math.max(Math.abs(shortcut.y - full.y), Math.abs(shortcut.z - full.z))));
        if (++shortcuts % 600 == 0) {
            System.out.println("[sleep/opt] sky blend check: " + shortcuts + " shortcuts, " + blends
                    + " full blends, largest difference " + worst);
        }
    }
}
