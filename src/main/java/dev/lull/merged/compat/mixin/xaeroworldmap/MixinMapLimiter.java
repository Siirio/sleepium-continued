package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"xaero.map.MapLimiter"},
   remap = false
)
public abstract class MixinMapLimiter {
   @Unique
   private long sleepc$lastVramPoll;

   @Inject(
      method = {"updateAvailableVRAM"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$throttleVramPoll(CallbackInfo ci) {
      int interval = CompatConfig.xaeroworldmapVramPollInterval;
      if (interval > 0) {
         long now = System.nanoTime() / 1000000L;
         if (now - this.sleepc$lastVramPoll < interval) {
            ci.cancel();
         } else {
            this.sleepc$lastVramPoll = now;
         }
      }
   }
}
