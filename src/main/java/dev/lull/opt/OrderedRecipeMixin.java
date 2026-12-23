package dev.lull.opt;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import dev.lull.optsupport.OrderedRecipes;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeManager.class)
public abstract class OrderedRecipeMixin {
    @Inject(method = "getRecipesFor", at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void sleep$matching(RecipeType<T> type, C grid, Level level,
            CallbackInfoReturnable<List<T>> result) {
        var recipes = byType(type);
        if (recipes instanceof ImmutableMap<ResourceLocation, T> immutable) {
            result.setReturnValue(OrderedRecipes.matching(immutable, grid, level,
                    Comparator.comparing(recipe -> recipe.getResultItem(level.registryAccess()).getDescriptionId())));
        }
    }

    @Shadow private <C extends Container, T extends Recipe<C>> Map<ResourceLocation, T> byType(RecipeType<T> type) {
        throw new AssertionError();
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
            at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void sleep$first(RecipeType<T> type, C grid, Level level,
                                                                      CallbackInfoReturnable<Optional<T>> result) {
        var recipes = byType(type);
        if (recipes instanceof ImmutableMap<ResourceLocation, T> immutable)
            result.setReturnValue(OrderedRecipes.first(immutable, grid, level));
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;",
            at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void sleep$previous(RecipeType<T> type, C grid, Level level,
            ResourceLocation previous, CallbackInfoReturnable<Optional<Pair<ResourceLocation, T>>> result) {
        var recipes = byType(type);
        if (recipes instanceof ImmutableMap<ResourceLocation, T> immutable)
            result.setReturnValue(OrderedRecipes.previousOrFirst(immutable, grid, level, previous));
    }
}
