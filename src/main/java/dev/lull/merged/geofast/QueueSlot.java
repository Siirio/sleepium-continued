// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

/** A bone queue that can be reused and reports its first use in a frame */
public interface QueueSlot {
   void sleep$reset(ObjectArrayList<BoneAnimationQueue> var1);

   void sleep$activate();
}
