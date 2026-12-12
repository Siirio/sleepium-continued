package dev.lull.merged.compat.mixin.cnc;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CncTickState;
import dev.lull.merged.compat.core.ModEntityFilter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"net.imasillylittleguy.cnc.procedures.CaribouDashDamageProcedure"},
   remap = false
)
public abstract class MixinCncCaribouDashDamage {
   @Inject(
      method = {"onEntityTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipWhenNoCaribouAround(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.cncGateCaribouDashScan && event != null) {
         LivingEntity entity = event.getEntity();
         if (entity != null) {
            if (ModEntityFilter.CNC_CARIBOU.matches(entity)) {
               CncTickState.markCaribouTick(entity);
            } else {
               if (!CncTickState.caribouTickedRecently(entity)) {
                  ci.cancel();
               }
            }
         }
      }
   }
}
