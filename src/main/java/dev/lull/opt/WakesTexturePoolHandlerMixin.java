package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Part of WakesTexturePoolMixin: the pool is emptied when Wakes resets its bricks (resolution change) or drops its handlers. */
@Pseudo
@Mixin(targets = "com.leclowndu93150.wakes.simulation.WakeHandler", remap = false)
public abstract class WakesTexturePoolHandlerMixin {
    @Inject(method = "reset", at = @At("TAIL"), require = 0)
    private void sleep$drainOnReset(CallbackInfo ci) {
        dev.lull.optsupport.WakesTexturePool.drain();
    }

    @Inject(method = "kill", at = @At("TAIL"), require = 0)
    private static void sleep$drainOnKill(CallbackInfo ci) {
        dev.lull.optsupport.WakesTexturePool.drain();
    }
}
