package dev.lull.merged.compat.core;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;

/**
 * Cullface for a baked face that lies on the block boundary. Called with the baked quad of an element that has no
 * cullface; the corners are final (element rotation, blockstate rotation and root transform are in them), so a quad
 * that passes {@link RenderFixRules#classify} lies on the plane it points out of whatever made it so. Mod models
 * only (not minecraft:, not forge:). Models that are translucent are left alone: glass-like blocks decide among
 * themselves which faces to skip (Block#skipRendering), and a cullface would change that.
 */
public final class RenderFixFaces {
    private RenderFixFaces() {
    }

    /** the direction to cull the quad with, or null to draw it as before */
    public static Direction decide(BakedQuad quad, IGeometryBakingContext context, ResourceLocation location) {
        String namespace = location.getNamespace();
        if (namespace.equals("minecraft") || namespace.equals("forge")) return null;
        RenderFixStats.Bake bake = RenderFixStats.current();
        int[] counts = bake != null ? bake.counts : new int[7];
        counts[RenderFixStats.FACES]++;
        if (translucent(bake, context)) {
            counts[RenderFixStats.TRANSLUCENT]++;
            return null;
        }
        int[] data = quad.getVertices();
        if (data.length < 32) {
            counts[RenderFixStats.DEGENERATE]++;
            return null;
        }
        float[] x = new float[4], y = new float[4], z = new float[4];
        for (int i = 0; i < 4; i++) {
            x[i] = Float.intBitsToFloat(data[i * 8]);
            y[i] = Float.intBitsToFloat(data[i * 8 + 1]);
            z[i] = Float.intBitsToFloat(data[i * 8 + 2]);
        }
        int result = RenderFixRules.classify(x, y, z, quad.getDirection().get3DDataValue());
        if (result >= 0) {
            counts[RenderFixStats.ADDED]++;
            return Direction.from3DDataValue(result);
        }
        switch (-result) {
            case RenderFixRules.OFF_PLANE -> counts[RenderFixStats.OFF_PLANE]++;
            case RenderFixRules.STICKS_OUT -> counts[RenderFixStats.STICKS_OUT]++;
            case RenderFixRules.WRONG_FACING -> counts[RenderFixStats.WRONG_FACING]++;
            default -> counts[RenderFixStats.DEGENERATE]++;
        }
        return null;
    }

    private static boolean translucent(RenderFixStats.Bake bake, IGeometryBakingContext context) {
        if (bake != null && bake.translucent >= 0) return bake.translucent == 1;
        ResourceLocation hint = context.getRenderTypeHint();
        boolean translucent = hint != null && hint.getNamespace().equals("minecraft") && hint.getPath().equals("translucent");
        if (bake != null) bake.translucent = translucent ? 1 : 0;
        return translucent;
    }
}
