package dev.lull.opt;

import net.irisshaders.iris.pipeline.PassTimers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns on Emberlens's own GPU timers (PassTimers: nothing else sets them on) and times the geometry between its
 * passes too, so one log line accounts for the whole world frame: every 2000 frames, "[passes] name=microseconds".
 * geo_opaque is the sky, terrain and entities up to the hand; geo_translucent what follows the deferred passes.
 * Measurement only, off unless asked.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public abstract class IrisPassTimersMixin {
    @Inject(method = "beginLevelRendering", at = @At("HEAD"), require = 0)
    private void sleep$on(CallbackInfo ci) {
        PassTimers.enabled = true;
    }

    @Inject(method = "renderShadows", at = @At("RETURN"), require = 0)
    private void sleep$opaque(CallbackInfo ci) {
        PassTimers.begin("geo_opaque");
    }

    @Inject(method = "beginHand", at = @At("HEAD"), require = 0)
    private void sleep$opaqueEnd(CallbackInfo ci) {
        PassTimers.end();
    }

    @Inject(method = "beginHand", at = @At("RETURN"), require = 0)
    private void sleep$hand(CallbackInfo ci) {
        PassTimers.begin("geo_hand");
    }

    @Inject(method = "beginTranslucents", at = @At("HEAD"), require = 0)
    private void sleep$handEnd(CallbackInfo ci) {
        PassTimers.end();
    }

    @Inject(method = "beginTranslucents", at = @At("RETURN"), require = 0)
    private void sleep$translucent(CallbackInfo ci) {
        PassTimers.begin("geo_translucent");
    }

    @Inject(method = "finalizeLevelRendering", at = @At("HEAD"), require = 0)
    private void sleep$translucentEnd(CallbackInfo ci) {
        PassTimers.end();
    }
}
