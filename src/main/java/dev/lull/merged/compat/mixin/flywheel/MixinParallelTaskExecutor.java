package dev.lull.merged.compat.mixin.flywheel;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ParkingNotifier;
import dev.engine_room.flywheel.impl.task.ParallelTaskExecutor;
import dev.engine_room.flywheel.impl.task.ThreadGroupNotifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {ParallelTaskExecutor.class},
   remap = false
)
public abstract class MixinParallelTaskExecutor {
   @Redirect(
      method = {"execute"},
      at = @At(
         value = "INVOKE",
         target = "Ldev/engine_room/flywheel/impl/task/ThreadGroupNotifier;postNotification()V"
      ),
      require = 0
   )
   private void sleepc$unparkWorkers(ThreadGroupNotifier notifier) {
      if (CompatConfig.flywheelParkWorkers) {
         ((ParkingNotifier.Holder)notifier).sleepc$parking().post();
      } else {
         notifier.postNotification();
      }
   }

   @Redirect(
      method = {"stopWorkers"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/Object;notifyAll()V"
      ),
      require = 0
   )
   private void sleepc$unparkOnStop(Object notifier) {
      notifier.notifyAll();
      if (notifier instanceof ParkingNotifier.Holder holder) {
         holder.sleepc$parking().postAll();
      }
   }
}
