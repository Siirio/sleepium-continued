package dev.lull.opt;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wakes deletes the GL texture of every 4x4-block wake brick that empties and makes a new one when a wake returns; the
 * delete (glDeleteTextures) was a measured stall on the render thread near water. Here a closed brick texture's id goes
 * to a small pool and the next new brick texture takes it: Wakes' constructor still sets every parameter and gives the
 * texture new empty storage of its size (glTexImage2D with no data), exactly as for a fresh id, so the picture is the
 * same. The pool is bounded and emptied when Wakes resets (resolution change) or quits.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.wakes.render.WakeTexture", remap = false)
public abstract class WakesTexturePoolMixin {
    @Shadow
    public int glTexId;
    @Shadow
    @Final
    public int res;
    @Shadow
    @Final
    private int resolutionScaling;

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/TextureUtil;generateTextureId()I"))
    private int sleep$take() {
        return dev.lull.optsupport.WakesTexturePool.take();
    }

    @Redirect(method = "close", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/TextureUtil;releaseTextureId(I)V"))
    private void sleep$give(int id) {
        dev.lull.optsupport.WakesTexturePool.give(id);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sleep$check(int resolution, boolean bricks, CallbackInfo ci) {
        if (dev.lull.optsupport.WakesTexturePool.VERIFY) dev.lull.optsupport.WakesTexturePool.verify(glTexId, resolutionScaling * res);
    }
}
