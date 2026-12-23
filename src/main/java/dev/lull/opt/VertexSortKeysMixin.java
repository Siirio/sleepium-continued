package dev.lull.opt;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.lull.optsupport.QuadSortKeys;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * VertexSorting.byDistance's keys (ORTHOGRAPHIC_Z: -z, DISTANCE_TO_ORIGIN: squared distance to 0,0,0) taken inside
 * BufferBuilder.putSortedQuadIndices, the vanilla order from QuadSortKeys: no comparator call per merge step, and no sort
 * at all when the keys already fall (the HUD).
 * Its own mixin class, not a part of VertexSortDirectMixin: Embium overwrites putSortedQuadIndices, and Mixin refuses an
 * injector into a method another mixin merged ("cannot inject into ... merged by": the Render thread died at the first
 * BufferBuilder load and the window hung). VertexSortDirectMixin stands beside Embium because it only redirects calls
 * to that method; this one goes into it, so it gives way to Embium (MixinYield), like to any other overwrite.
 */
@Mixin(BufferBuilder.class)
public abstract class VertexSortKeysMixin {
    @Unique private static final Vector3f SLEEP$ORIGIN = new Vector3f();

    @Redirect(method = "putSortedQuadIndices", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexSorting;sort([Lorg/joml/Vector3f;)[I"))
    private int[] sleep$sortKeys(VertexSorting vertexSorting, Vector3f[] points) {
        float[] keys = new float[points.length];
        if (vertexSorting == VertexSorting.ORTHOGRAPHIC_Z) {
            for (int i = 0; i < keys.length; i++) keys[i] = -points[i].z();
        } else if (vertexSorting == VertexSorting.DISTANCE_TO_ORIGIN) {
            for (int i = 0; i < keys.length; i++) keys[i] = SLEEP$ORIGIN.distanceSquared(points[i]);
        } else {
            return vertexSorting.sort(points);
        }
        return QuadSortKeys.orderDescending(keys);
    }
}
