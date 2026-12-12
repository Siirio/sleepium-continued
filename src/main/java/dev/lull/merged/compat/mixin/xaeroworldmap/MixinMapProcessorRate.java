package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;

@Mixin(
   value = {MapProcessor.class},
   remap = false
)
public abstract class MixinMapProcessorRate {
   @Unique
   private long sleepc$lastRenderProcess;

   @Inject(
      method = {"onRenderProcess"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$capRenderProcessRate(Minecraft mc, CallbackInfo ci) {
      int interval = CompatConfig.xaeroworldmapRenderProcessInterval;
      if (interval > 0 && !(mc.screen instanceof GuiMap)) {
         long now = System.nanoTime() / 1000000L;
         if (now - this.sleepc$lastRenderProcess < interval) {
            ci.cancel();
         } else {
            this.sleepc$lastRenderProcess = now;
         }
      }
   }
}
