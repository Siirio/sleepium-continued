package dev.lull.opt;

import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Without a shader pack, Emberlens's entity buffering is not started, so the level is drawn through vanilla's buffer
 * source, which Sleepium's entity batching and part drawing need. The targets are the methods Emberlens's own mixin
 * adds to RenderBuffers (hence the later priority); without Emberlens there is nothing to hold back. Begin and end of
 * one level render always take the same side, and each RenderBuffers (the shadow pass has its own) counts for itself.
 * Emberlens's other hooks use its buffer only when {@code bufferSource()} returns it.
 */
@Mixin(value = RenderBuffers.class, priority = 1500)
public abstract class HoldEntityBufferingMixin {
    @Unique private int sleep$depth;
    @Unique private boolean sleep$held;

    @Inject(method = "beginLevelRendering", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void sleep$holdBegin(CallbackInfo ci) {
        if (sleep$depth++ == 0) sleep$held = !dev.lull.optsupport.ShaderPack.on();
        if (sleep$held) ci.cancel();
    }

    @Inject(method = "endLevelRendering", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void sleep$holdEnd(CallbackInfo ci) {
        sleep$depth--;
        if (sleep$held) ci.cancel();
    }
}
