package dev.lull.opt;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import org.lwjgl.opengl.GL15C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.nio.ByteBuffer;

/**
 * A changing buffer whose new contents fit is written over, not allocated anew. After ImmediatelyFast's
 * fast_buffer_upload (RaphiMC, LGPL-3.0-or-later), which leaves Apple's driver alone.
 */
@Mixin(value = VertexBuffer.class, priority = 500)
public abstract class IfBufferUploadMixin {
    @Unique private static Boolean sleep$apple;
    @Unique private int sleep$vertexBytes;
    @Unique private int sleep$indexBytes;

    @Unique
    private static boolean sleep$write(int target, ByteBuffer data, int usage, int have) {
        if (sleep$apple == null) sleep$apple = GlUtil.getVendor().startsWith("Apple");
        if (sleep$apple || usage == GL15C.GL_STATIC_DRAW || data.remaining() > have) {
            RenderSystem.glBufferData(target, data, usage);
            return true;
        }
        GL15C.glBufferSubData(target, 0, data);
        return false;
    }

    @Redirect(method = "uploadVertexBuffer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;glBufferData(ILjava/nio/ByteBuffer;I)V"))
    private void sleep$vertices(int target, ByteBuffer data, int usage) {
        int size = data.remaining();
        if (sleep$write(target, data, usage, sleep$vertexBytes)) sleep$vertexBytes = size;
    }

    @Redirect(method = "uploadIndexBuffer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;glBufferData(ILjava/nio/ByteBuffer;I)V"))
    private void sleep$indices(int target, ByteBuffer data, int usage) {
        int size = data.remaining();
        if (sleep$write(target, data, usage, sleep$indexBytes)) sleep$indexBytes = size;
    }
}
