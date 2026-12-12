package dev.lull.merged.compat.mixin.flywheel;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ParkingNotifier;
import dev.engine_room.flywheel.impl.task.ThreadGroupNotifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   targets = {"dev.engine_room.flywheel.impl.task.ParallelTaskExecutor$WorkerThread"},
   remap = false
)
public abstract class MixinParallelTaskExecutorWorker {
   @Redirect(
      method = {"spinThenWait"},
      at = @At(
         value = "INVOKE",
         target = "Ldev/engine_room/flywheel/impl/task/ThreadGroupNotifier;awaitNotification()V"
      ),
      require = 0
   )
   private void sleepc$parkWorker(ThreadGroupNotifier notifier) {
      if (CompatConfig.flywheelParkWorkers) {
         ((ParkingNotifier.Holder)notifier).sleepc$parking().await();
      } else {
         notifier.awaitNotification();
      }
   }
}
