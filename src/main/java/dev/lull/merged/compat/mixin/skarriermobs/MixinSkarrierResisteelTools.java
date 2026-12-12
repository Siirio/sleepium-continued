package dev.lull.merged.compat.mixin.skarriermobs;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.SkarrierTags;
import net.mcreator.skarriermobs.procedures.ResisteelToolsEffectProcedure;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ResisteelToolsEffectProcedure.class},
   remap = false
)
public abstract class MixinSkarrierResisteelTools {
   @Inject(
      method = {"onEntityTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipEmptyHands(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.skarriermobsLeanResisteelToolScan && event != null) {
         LivingEntity entity = event.getEntity();
         if (entity != null && !entity.getMainHandItem().is(SkarrierTags.RESISTEEL_TOOLS)) {
            ci.cancel();
         }
      }
   }
}
