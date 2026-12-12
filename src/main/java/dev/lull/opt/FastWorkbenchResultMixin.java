package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.fastworkbench.LastRecipe;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * Crafting grids try the recipe they last made before searching all of them: shift-clicking a stack out of the result
 * slot is much faster with many mods. If two recipes fit the same grid, the one used before stays.
 */
@Mixin(CraftingMenu.class)
public abstract class FastWorkbenchResultMixin {
    @SuppressWarnings("unchecked")
    @WrapOperation(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"))
    private static Optional<?> sleep$lastFirst(RecipeManager recipes, RecipeType<?> type, Container grid, Level level,
                                               Operation<Optional<?>> original, @Local(argsOnly = true) ResultContainer result) {
        Recipe<?> last = ((LastRecipe) result).sleep$last();
        // the same object still known by its id: not a recipe from before a reload
        if (type == RecipeType.CRAFTING && last instanceof CraftingRecipe crafting && grid instanceof CraftingContainer container
                && recipes.byKey(last.getId()).orElse(null) == last && crafting.matches(container, level)) {
            return Optional.of(crafting);
        }
        return original.call(recipes, type, grid, level);
    }
}
