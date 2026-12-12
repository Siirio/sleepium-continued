package dev.lull.merged.compat.mixin.cnc;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CncWechugeFogCache;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"net.imasillylittleguy.cnc.procedures.FogColorSetupProcedure"},
   remap = false
)
public abstract class MixinCncFogColorSetup {
   @Inject(
      method = {"computeFogColor"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$cachePerClientTick(ComputeFogColor event, CallbackInfo ci) {
      if (CompatConfig.cncCacheWechugeFogScan && event != null) {
         ClientLevel level = Minecraft.getInstance().level;
         Camera camera = event.getCamera();
         Entity entity = camera == null ? null : camera.getEntity();
         if (level != null && entity != null) {
            if (!CncWechugeFogCache.nearCamera(level, entity.getPosition((float)event.getPartialTick()))) {
               ci.cancel();
            }
         }
      }
   }
}
