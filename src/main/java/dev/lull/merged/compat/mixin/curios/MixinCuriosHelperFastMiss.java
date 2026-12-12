package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CurioPresenceCache;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.common.CuriosHelper;

@Mixin(
   value = {CuriosHelper.class},
   remap = false
)
public abstract class MixinCuriosHelperFastMiss {
   @Inject(
      method = {"findEquippedCurio(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$fastEquippedMiss(Item item, LivingEntity livingEntity, CallbackInfoReturnable<Optional<ImmutableTriple<String, Integer, ItemStack>>> cir) {
      if (CompatConfig.curiosFastEquippedItemMiss) {
         if (!CurioPresenceCache.mayHaveEquipped(livingEntity, item)) {
            cir.setReturnValue(Optional.empty());
         }
      }
   }
}
