package dev.lull.merged.compat.mixin.skarriermobs;

import dev.lull.merged.compat.CompatConfig;
import net.mcreator.skarriermobs.init.SkarrierMobsModItems;
import net.mcreator.skarriermobs.init.SkarrierMobsModMobEffects;
import net.mcreator.skarriermobs.procedures.ResisteelSwordEffectProcedure;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ResisteelSwordEffectProcedure.class},
   remap = false
)
public abstract class MixinSkarrierResisteelSword {
   @Inject(
      method = {"onEntityTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipEffectlessEntities(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.skarriermobsLeanResisteelSwordScan && event != null) {
         LivingEntity entity = event.getEntity();
         if (entity != null && entity.getMainHandItem().getItem() != SkarrierMobsModItems.RESISTEEL_SWORD.get()) {
            if (!entity.hasEffect((MobEffect)SkarrierMobsModMobEffects.RESISTEEL_DAMAGE_BOOST.get())) {
               ci.cancel();
            }
         }
      }
   }
}
