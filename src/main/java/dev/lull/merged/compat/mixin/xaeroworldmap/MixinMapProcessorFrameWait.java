package dev.lull.merged.compat.mixin.xaeroworldmap;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import java.util.concurrent.locks.LockSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import xaero.map.MapProcessor;

@Mixin(
   value = {MapProcessor.class},
   remap = false
)
public abstract class MixinMapProcessorFrameWait {
   @Shadow
   private long renderStartTime;

   @Shadow
   public abstract boolean actuallySkippingWorldRender();

   @WrapMethod(
      method = {"resetRenderStartTime"},
      require = 0
   )
   private void sleepc$idleMapFrameWait(Operation<Void> original) {
      if (CompatConfig.xaeroworldmapIdleMapFrameWait && this.actuallySkippingWorldRender()) {
         long deadline = this.renderStartTime + 1600000L;
         long spinTail = CompatConfig.xaeroworldmapMapFrameSpinTail * 1000L;

         for (long remaining = deadline - System.nanoTime(); remaining > 0L; remaining = deadline - System.nanoTime()) {
            if (remaining > spinTail) {
               LockSupport.parkNanos(remaining - spinTail);
            } else {
               Thread.onSpinWait();
            }
         }

         this.renderStartTime = -1L;
      } else {
         original.call(new Object[0]);
      }
   }
}
