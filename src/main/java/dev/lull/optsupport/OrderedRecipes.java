package dev.lull.optsupport;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/** Read the current map on every call. Do not cache matches or run mod predicates on worker threads. */
public final class OrderedRecipes {
    private OrderedRecipes() {}

    /** Keep the encounter order for equal keys and run all matches before comparing results. */
    public static <C extends Container, T extends Recipe<C>> List<T> matching(
            ImmutableMap<ResourceLocation, T> recipes, C grid, Level level, Comparator<? super T> order) {
        var values = recipes.values().asList();
        var result = new ArrayList<T>();
        for (int i = 0; i < values.size(); i++) {
            T recipe = values.get(i);
            if (recipe.matches(grid, level)) result.add(recipe);
        }
        if (result.size() > 1) result.sort(order);
        return result;
    }

    public static <C extends Container, T extends Recipe<C>> Optional<T> first(
            ImmutableMap<ResourceLocation, T> recipes, C grid, Level level) {
        var values = recipes.values().asList();
        for (int i = 0; i < values.size(); i++) {
            T recipe = values.get(i);
            if (recipe.matches(grid, level)) return Optional.of(recipe);
        }
        return Optional.empty();
    }

    public static <C extends Container, T extends Recipe<C>> Optional<Pair<ResourceLocation, T>> previousOrFirst(
            ImmutableMap<ResourceLocation, T> recipes, C grid, Level level, ResourceLocation previous) {
        if (previous != null) {
            T recipe = recipes.get(previous);
            if (recipe != null && recipe.matches(grid, level)) return Optional.of(Pair.of(previous, recipe));
        }
        // The fallback includes the old key again, as in Forge. Return the map key, not recipe.getId().
        var values = recipes.values().asList();
        for (int i = 0; i < values.size(); i++) {
            T recipe = values.get(i);
            if (recipe.matches(grid, level)) return Optional.of(Pair.of(recipes.keySet().asList().get(i), recipe));
        }
        return Optional.empty();
    }
}
