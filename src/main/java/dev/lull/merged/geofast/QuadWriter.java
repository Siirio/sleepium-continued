// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.jellysquid.mods.sodium.client.render.vertex.buffer.SodiumBufferBuilder;
import net.caffeinemc.mods.sodium.api.util.ColorABGR;
import net.caffeinemc.mods.sodium.api.util.NormI8;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.ColorAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.LightAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.NormalAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.OverlayAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.PositionAttribute;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.TextureAttribute;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatRegistry;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

/**
 * A GeckoLib quad written to the entity buffer in one block, through the renderer's vertex writer. Only loaded with
 * Embium. The memory comes from the thread's own stack: GeckoLib also runs on the render workers.
 */
public final class QuadWriter {
    /** off: GeckoLib's own vertex calls, for the pixel comparison */
    public static boolean enabled = true;
    private static final int STRIDE = 36;
    private static final VertexFormatDescription FORMAT = VertexFormatRegistry.instance().get(DefaultVertexFormat.NEW_ENTITY);

    private QuadWriter() {}

    /** The fallback's one vector on the render thread (from Bons and Furious' QuadVertices, GPL-3.0). */
    public static final org.joml.Vector4f SCRATCH = new org.joml.Vector4f();

    /** whether the quad was written: only into a plain entity buffer */
    public static boolean write(GeoQuad quad, Matrix4f pose, Vector3f normal, VertexConsumer buffer, int light, int overlay,
            float red, float green, float blue, float alpha) {
        if (!enabled || !entityBuffer(buffer)) return false;
        VertexBufferWriter writer = VertexBufferWriter.tryOf(buffer);
        if (writer == null) return false;
        GeoVertex[] vertices = quad.vertices();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long start = stack.nmalloc(4, vertices.length * STRIDE), ptr = start;
            int color = ColorABGR.pack((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F), (int) (alpha * 255.0F));
            int packedNormal = NormI8.pack(normal.x(), normal.y(), normal.z());
            Vector3f at = new Vector3f();
            for (GeoVertex vertex : vertices) {
                vertex.position().mulPosition(pose, at);
                PositionAttribute.put(ptr, at.x(), at.y(), at.z());
                ColorAttribute.set(ptr + 12, color);
                TextureAttribute.put(ptr + 16, vertex.texU(), vertex.texV());
                OverlayAttribute.set(ptr + 24, overlay);
                LightAttribute.set(ptr + 28, light);
                NormalAttribute.set(ptr + 32, packedNormal);
                ptr += STRIDE;
            }
            writer.push(stack, start, vertices.length, FORMAT);
        }
        return true;
    }

    private static boolean entityBuffer(VertexConsumer buffer) {
        BufferBuilder builder = buffer instanceof BufferBuilder plain ? plain
                : buffer instanceof SodiumBufferBuilder wrapped ? wrapped.getOriginalBufferBuilder() : null;
        return builder != null && builder.format == DefaultVertexFormat.NEW_ENTITY;
    }
}
