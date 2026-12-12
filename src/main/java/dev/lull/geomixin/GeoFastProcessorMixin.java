// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import dev.lull.merged.geofast.ControllerQueues;
import dev.lull.merged.geofast.FastTick;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoModel;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;

/** The same animation step, walking only the queues that got points (GeoThrottleMixin's injections stay around it). */
@Mixin(value = AnimationProcessor.class, remap = false)
public abstract class GeoFastProcessorMixin<T extends GeoAnimatable> {
    @Shadow @Final private Map<String, CoreGeoBone> bones;
    @Shadow public boolean reloadAnimations;
    @Unique private final FastTick sleep$tick = new FastTick();

    /**
     * @author gbf (com.moepus), ported
     * @reason one pass over the used bone queues instead of all of them
     */
    @Overwrite
    public void tickAnimation(T animatable, CoreGeoModel<T> model, AnimatableManager<T> manager, double animTime,
            AnimationState<T> state, boolean crashWhenCantFindBone) {
        Map<String, BoneSnapshot> snapshots = sleep$tick.updateBoneSnapshots(bones.values(), manager.getBoneSnapshotCollection());
        for (AnimationController<T> controller : manager.getAnimationControllers().values()) {
            ControllerQueues queues = (ControllerQueues) controller;
            if (reloadAnimations) {
                controller.forceAnimationReset();
                controller.getBoneAnimationQueues().clear();
            }
            queues.sleep$beginFrame();
            queues.sleep$setJustStarting(manager.isFirstTick());
            state.withController(controller);
            controller.process(model, state, bones, snapshots, animTime, crashWhenCantFindBone);
            sleep$tick.applyActiveQueues(controller, snapshots);
        }
        reloadAnimations = false;
        sleep$tick.configureReset(animTime, animatable.getBoneResetTime());
        sleep$tick.resetBones(bones.values(), snapshots);
        ((GeoFastManagerAccessor) manager).sleep$finishFirstTick();
    }
}
