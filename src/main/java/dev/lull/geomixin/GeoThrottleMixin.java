package dev.lull.geomixin;

import dev.lull.merged.geothrottle.FarPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.core.animation.AnimationState;

/** A far mob's animation is computed at most 20 times a second; between, its last pose is put back (FarPose). */
@Mixin(value = AnimationProcessor.class, remap = false)
public abstract class GeoThrottleMixin<T extends GeoAnimatable> {
    @Inject(method = "tickAnimation", at = @At("HEAD"), cancellable = true)
    private void sleep$reuseFarPose(T animatable, CoreGeoModel<T> model, AnimatableManager<T> manager, double time,
            AnimationState<T> state, boolean crashIfNoBone, CallbackInfo ci) {
        if (FarPose.reuse((AnimationProcessor<?>) (Object) this, animatable, manager, state)) ci.cancel();
    }

    @Inject(method = "tickAnimation", at = @At("RETURN"))
    private void sleep$keepFarPose(T animatable, CoreGeoModel<T> model, AnimatableManager<T> manager, double time,
            AnimationState<T> state, boolean crashIfNoBone, CallbackInfo ci) {
        FarPose.keep((AnimationProcessor<?>) (Object) this, animatable, manager, state);
    }
}
