package dev.lull.merged.compat.mixin.farmandcharm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PatchLog;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.satisfy.farm_and_charm.core.block.entity.SiloBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SiloBlockEntity.dry() looks up the drying recipe (a stream over all silo recipes) for each of up to 81 slots every tick and
 * only then tests "recipe present and stack not empty". The lookup has no side effects, so for an empty stack the result of
 * the test is false whatever the lookup says: the lookup is left out for those slots.
 */
@Mixin(
   value = {SiloBlockEntity.class},
   remap = false
)
public abstract class MixinSiloDry {
   @SuppressWarnings({"rawtypes"})
   @WrapOperation(
      method = {"dry"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/satisfy/farm_and_charm/core/block/SiloBlock;getDryItemRecipe(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Ljava/util/Optional;"
      )},
      require = 0
   )
   private Optional sleepc$emptySlotFirst(Level level, ItemStack stack, Operation<Optional> original) {
      if (CompatConfig.farmandcharmSkipEmptySiloLookup && stack.isEmpty()) {
         PatchLog.applied("farmandcharm.skipEmptySiloLookup", "silo drying checks a slot is empty before looking up its recipe");
         return Optional.empty();
      }

      return original.call(level, stack);
   }
}
