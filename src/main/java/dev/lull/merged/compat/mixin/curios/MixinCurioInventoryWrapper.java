package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CurioPresenceCache;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability.CurioInventoryWrapper;

@Mixin(
   value = {CurioInventoryWrapper.class},
   remap = false
)
public abstract class MixinCurioInventoryWrapper implements ICuriosItemHandler {
   @Inject(
      method = {"findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$fastFindFirstMiss(Item item, CallbackInfoReturnable<Optional<SlotResult>> cir) {
      if (CompatConfig.curiosFastFindFirstMiss) {
         LivingEntity wearer = this.getWearer();
         if (wearer != null && !CurioPresenceCache.mayHaveEquipped(wearer, item)) {
            cir.setReturnValue(Optional.empty());
         }
      }
   }

   @Inject(
      method = {"setCurios(Ljava/util/Map;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$invalidateOnSetCurios(Map<String, ICurioStacksHandler> curios, CallbackInfo ci) {
      CurioPresenceCache.invalidate(this.getWearer());
   }

   @Inject(
      method = {"reset()V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$invalidateOnReset(CallbackInfo ci) {
      CurioPresenceCache.invalidate(this.getWearer());
   }
}
