package org.embeddedt.embeddium.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;

/**
 * A drawer that may take a baked quad bound for a buffer builder before it is written (Sleepium's quads drawn from
 * graphics memory). False: the quad is written as usual.
 */
public interface QuadSink {
    boolean put(BufferBuilder builder, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g, float b, float a,
                int[] lights, int overlay, boolean readAlpha);
}
