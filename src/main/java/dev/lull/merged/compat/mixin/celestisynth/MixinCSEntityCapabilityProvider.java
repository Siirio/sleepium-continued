package dev.lull.merged.compat.mixin.celestisynth;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CelestisynthCapHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"org.thecelestialworkshop.celestisynth.common.capabilities.CSEntityCapabilityProvider"},
   remap = false
)
public abstract class MixinCSEntityCapabilityProvider {
   @Inject(
      method = {"get"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$fastCsCap(LivingEntity entity, CallbackInfoReturnable<LazyOptional<?>> cir) {
      if (CompatConfig.celestisynthFastCapabilityLookup && entity != null && !entity.isRemoved()) {
         if (entity instanceof CelestisynthCapHolder holder) {
            if (holder.sleepc$getCsCap() instanceof LazyOptional<?> cached && cached.isPresent()) {
               cir.setReturnValue(cached);
            }
         }
      }
   }

   @Inject(
      method = {"get"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$rememberCsCap(LivingEntity entity, CallbackInfoReturnable<LazyOptional<?>> cir) {
      if (CompatConfig.celestisynthFastCapabilityLookup && entity != null && !entity.isRemoved()) {
         if (entity instanceof CelestisynthCapHolder holder) {
            holder.sleepc$setCsCap(cir.getReturnValue());
         }
      }
   }
}
