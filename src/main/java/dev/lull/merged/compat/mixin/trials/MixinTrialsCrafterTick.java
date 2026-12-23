package dev.lull.merged.compat.mixin.trials;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CrafterEmptyGrid;
import dev.lull.merged.compat.core.PatchLog;
import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.salju.trialstowers.block.CrafterEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trials' crafter asks the recipe manager for a crafting recipe on every tick, an empty grid included, which walks every
 * crafting recipe of the pack. When the grid is empty and the loaded recipe set has already been seen to match no empty grid,
 * the answer is known to be "none" and the lookup is not made; the rest of the tick (clearing the result slot) runs as before.
 */
@Mixin(
   value = {CrafterEntity.class},
   remap = false
)
public abstract class MixinTrialsCrafterTick {
   @SuppressWarnings({"rawtypes", "unchecked"})
   @WrapOperation(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/crafting/RecipeManager;m_44015_(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"
      )},
      require = 0
   )
   private static Optional sleepc$noLookupForEmptyGrid(RecipeManager manager, RecipeType type, Container grid, Level level, Operation<Optional> original) {
      if (!CompatConfig.trialsSkipEmptyCrafterLookup) {
         return original.call(manager, type, grid, level);
      }

      for (int i = 0; i < grid.getContainerSize(); i++) {
         if (!grid.getItem(i).isEmpty()) {
            return original.call(manager, type, grid, level);
         }
      }

      if (CrafterEmptyGrid.knownNoMatch(manager)) {
         PatchLog.applied("trials.skipEmptyCrafterLookup", "empty crafters no longer search the recipe list every tick");
         return Optional.empty();
      }

      Optional found = original.call(manager, type, grid, level);
      CrafterEmptyGrid.learn(manager, found.isPresent());
      return found;
   }
}
