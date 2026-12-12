// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import software.bernie.geckolib.core.animation.EasingType;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

/** What the fast animation step needs of a controller */
public interface ControllerQueues {
   void sleep$beginFrame();

   ObjectArrayList<BoneAnimationQueue> sleep$getActiveQueues();

   void sleep$setJustStarting(boolean var1);

   EasingType sleep$getEasingType();
}
