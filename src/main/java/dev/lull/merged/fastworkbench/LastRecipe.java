package dev.lull.merged.fastworkbench;

import net.minecraft.world.item.crafting.Recipe;

/** a crafting result container that remembers the recipe it last held (FastWorkbenchLastMixin) */
public interface LastRecipe {
    Recipe<?> sleep$last();
}
