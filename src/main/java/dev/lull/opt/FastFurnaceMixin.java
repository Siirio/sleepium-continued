package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/**
 * A furnace whose input has no recipe no longer searches every recipe again each time it asks: the failed input is
 * remembered until it changes or the recipes are reloaded. A found recipe vanilla already remembers.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FastFurnaceMixin {
    @Unique private ItemStack sleep$noRecipeFor;
    @Unique private RecipeManager sleep$noRecipeIn;

    @WrapOperation(method = {"serverTick", "getTotalCookTime"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;getRecipeFor(Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;"))
    private static Optional<?> sleep$remember(RecipeManager.CachedCheck<?, ?> check, Container container, Level level,
                                              Operation<Optional<?>> original) {
        if (level == null || !(container instanceof AbstractFurnaceBlockEntity)) return original.call(check, container, level);
        FastFurnaceMixin furnace = (FastFurnaceMixin) (Object) container;
        ItemStack input = container.getItem(0);
        if (furnace.sleep$noRecipeIn == level.getRecipeManager() && furnace.sleep$noRecipeFor != null
                && ItemStack.matches(furnace.sleep$noRecipeFor, input)) {
            return Optional.empty();
        }
        Optional<?> found = original.call(check, container, level);
        if (found.isPresent() || input.isEmpty()) {
            furnace.sleep$noRecipeFor = null;
        } else {
            furnace.sleep$noRecipeFor = input.copy();
            furnace.sleep$noRecipeIn = level.getRecipeManager();
        }
        return found;
    }
}
