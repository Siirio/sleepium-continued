// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import dev.lull.merged.geofast.ControllerQueues;
import dev.lull.merged.geofast.QueueManager;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

/** Bone queues are kept between frames; the ones a controller reads this frame are listed. */
@Mixin(value = AnimationController.class, remap = false)
public abstract class GeoFastControllerMixin<T extends GeoAnimatable> implements ControllerQueues {
    @Shadow @Final protected Map<String, BoneAnimationQueue> boneAnimationQueues;
    @Shadow @Final protected T animatable;
    @Shadow protected boolean isJustStarting;
    @Shadow protected Function<T, EasingType> overrideEasingTypeFunction;
    @Unique private final QueueManager sleep$queues = new QueueManager();

    /**
     * @author gbf (com.moepus), ported
     * @reason the queues are cleared and reused instead of made again every frame
     */
    @Overwrite
    private void createInitialQueues(Collection<CoreGeoBone> bones) {
        sleep$queues.prepare(boneAnimationQueues, bones);
    }

    @Redirect(method = {"process", "processCurrentAnimation"},
            at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 0),
            slice = @Slice(from = @At(value = "FIELD", opcode = 180,
                    target = "Lsoftware/bernie/geckolib/core/animation/AnimationController;boneAnimationQueues:Ljava/util/Map;")))
    private Object sleep$track(Map<?, ?> map, Object key) {
        Object value = map.get(key);
        if (value instanceof BoneAnimationQueue queue) sleep$queues.activate(queue);
        return value;
    }

    @Override
    public void sleep$beginFrame() {
        sleep$queues.beginFrame();
    }

    @Override
    public ObjectArrayList<BoneAnimationQueue> sleep$getActiveQueues() {
        return sleep$queues.activeQueues();
    }

    @Override
    public void sleep$setJustStarting(boolean justStarting) {
        isJustStarting = justStarting;
    }

    @Override
    public EasingType sleep$getEasingType() {
        return overrideEasingTypeFunction.apply(animatable);
    }
}
