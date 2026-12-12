// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import dev.lull.merged.geofast.QueueSlot;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import software.bernie.geckolib.core.keyframe.AnimationPointQueue;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

@Mixin(value = BoneAnimationQueue.class, remap = false)
public abstract class GeoFastQueueMixin implements QueueSlot {
    @Unique private ObjectArrayList<BoneAnimationQueue> sleep$list;
    @Unique private boolean sleep$active;

    @Shadow public abstract AnimationPointQueue rotationXQueue();
    @Shadow public abstract AnimationPointQueue rotationYQueue();
    @Shadow public abstract AnimationPointQueue rotationZQueue();
    @Shadow public abstract AnimationPointQueue positionXQueue();
    @Shadow public abstract AnimationPointQueue positionYQueue();
    @Shadow public abstract AnimationPointQueue positionZQueue();
    @Shadow public abstract AnimationPointQueue scaleXQueue();
    @Shadow public abstract AnimationPointQueue scaleYQueue();
    @Shadow public abstract AnimationPointQueue scaleZQueue();

    @Override
    public void sleep$reset(ObjectArrayList<BoneAnimationQueue> list) {
        rotationXQueue().clear();
        rotationYQueue().clear();
        rotationZQueue().clear();
        positionXQueue().clear();
        positionYQueue().clear();
        positionZQueue().clear();
        scaleXQueue().clear();
        scaleYQueue().clear();
        scaleZQueue().clear();
        sleep$list = list;
        sleep$active = false;
    }

    @Override
    public void sleep$activate() {
        if (!sleep$active && sleep$list != null) {
            sleep$active = true;
            sleep$list.add((BoneAnimationQueue) (Object) this);
        }
    }
}
