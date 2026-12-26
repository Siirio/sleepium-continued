package dev.lull.geomixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.merged.geofast.QuadWriter;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * GeoRenderer's createVerticesOfQuad with a block write in front (the idea is gbf's, which replaces renderCube; this
 * keeps GeckoLib's own renderCube, so each version's flat-face fix stays). A renderer with its own
 * createVerticesOfQuad keeps it.
 */
@Mixin(value = GeoRenderer.class, remap = false)
public interface GeoFastQuadMixin {
    /**
     * @author Sleepium
     * @reason one block write per quad into the entity buffer
     */
    @Overwrite
    default void createVerticesOfQuad(GeoQuad quad, Matrix4f poseState, Vector3f normal, VertexConsumer buffer, int packedLight,
            int packedOverlay, float red, float green, float blue, float alpha) {
        if (QuadWriter.write(quad, poseState, normal, buffer, packedLight, packedOverlay, red, green, blue, alpha)) return;
        Vector4f scratch = com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? dev.lull.merged.geofast.QuadWriter.SCRATCH : new Vector4f();
        for (GeoVertex vertex : quad.vertices()) {   // GeckoLib's own body
            Vector3f position = vertex.position();
            Vector4f at = poseState.transform(scratch.set(position.x(), position.y(), position.z(), 1.0F));
            buffer.vertex(at.x(), at.y(), at.z(), red, green, blue, alpha, vertex.texU(), vertex.texV(), packedOverlay,
                    packedLight, normal.x(), normal.y(), normal.z());
        }
    }
}
