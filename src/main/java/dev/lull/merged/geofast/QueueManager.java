// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collection;
import java.util.Map;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.keyframe.BoneAnimationQueue;

/** A controller's bone queues, kept between frames, and the list of those used this frame */
public final class QueueManager {
   private final ObjectArrayList<BoneAnimationQueue> activeQueues = new ObjectArrayList();

   public void beginFrame() {
      this.activeQueues.clear();
   }

   public void prepare(Map<String, BoneAnimationQueue> queues, Collection<CoreGeoBone> bones) {
      this.beginFrame();
      if (!hasSameBoneLayout(queues, bones)) {
         this.rebuild(queues, bones);
      } else {
         for (CoreGeoBone bone : bones) {
            this.reset(queues.get(bone.getName()));
         }
      }
   }

   public ObjectArrayList<BoneAnimationQueue> activeQueues() {
      return this.activeQueues;
   }

   public void activate(BoneAnimationQueue queue) {
      ((QueueSlot)(Object)queue).sleep$activate();
   }

   static boolean hasSameBoneLayout(Map<String, BoneAnimationQueue> queues, Collection<CoreGeoBone> bones) {
      if (queues.size() != bones.size()) {
         return false;
      } else {
         for (CoreGeoBone bone : bones) {
            BoneAnimationQueue queue = queues.get(bone.getName());
            if (queue == null || queue.bone() != bone) {
               return false;
            }
         }

         return true;
      }
   }

   private void rebuild(Map<String, BoneAnimationQueue> queues, Collection<CoreGeoBone> bones) {
      queues.clear();

      for (CoreGeoBone bone : bones) {
         BoneAnimationQueue queue = new BoneAnimationQueue(bone);
         this.reset(queue);
         queues.put(bone.getName(), queue);
      }
   }

   private void reset(BoneAnimationQueue queue) {
      ((QueueSlot)(Object)queue).sleep$reset(this.activeQueues);
   }
}
