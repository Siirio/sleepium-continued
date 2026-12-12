package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CuriosSlotCache;
import dev.lull.merged.compat.core.EntitySlotCacheHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.common.event.CuriosEventHandler;

@Mixin(
   value = {CuriosEventHandler.class},
   remap = false
)
public abstract class MixinCuriosEventHandler {
   @Inject(
      method = {"tick(Lnet/minecraftforge/event/entity/living/LivingEvent$LivingTickEvent;)V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$skipRedundantCuriosTick(LivingTickEvent event, CallbackInfo ci) {
      LivingEntity entity = event.getEntity();
      if (!(entity instanceof Player)) {
         if (CompatConfig.curiosSkipClientTickOnNonPlayers && entity.level().isClientSide()) {
            ci.cancel();
         } else {
            if (CompatConfig.curiosSkipSlotlessEntities && !sleepc$hasCurioSlots(entity)) {
               ci.cancel();
            }
         }
      }
   }

   @Unique
   private static boolean sleepc$hasCurioSlots(LivingEntity entity) {
      if (CompatConfig.curiosCacheEntitySlotLookup && entity instanceof EntitySlotCacheHolder holder) {
         int generation = CuriosSlotCache.generation();
         if (holder.sleepc$slotCacheGeneration() == generation) {
            return holder.sleepc$slotCacheValue();
         } else {
            boolean hasSlots = !CuriosApi.getEntitySlots(entity).isEmpty();
            holder.sleepc$storeSlotCache(generation, hasSlots);
            return hasSlots;
         }
      } else {
         return !CuriosApi.getEntitySlots(entity).isEmpty();
      }
   }
}
