package dev.lull.merged.compat.mixin.skarriermobs;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ModEntityFilter;
import net.mcreator.skarriermobs.init.EntityAnimationFactory;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityAnimationFactory.class},
   remap = false
)
public abstract class MixinSkarrierEntityAnimationFactory {
   @Inject(
      method = {"onEntityTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipForeignEntities(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.skarriermobsSkipForeignEntityAnimations && event != null) {
         if (!ModEntityFilter.SKARRIER_MOBS.matches(event.getEntity())) {
            ci.cancel();
         }
      }
   }
}
