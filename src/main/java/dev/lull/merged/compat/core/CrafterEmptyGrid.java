package dev.lull.merged.compat.core;

import java.lang.ref.WeakReference;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Remembers, per RecipeManager (a datapack reload makes a new one), whether any crafting recipe matched an empty grid
 * when it was asked. Only a recipe set that did not match lets the crafter skip the lookup for an empty grid.
 */
public final class CrafterEmptyGrid {
   private record Known(WeakReference<RecipeManager> manager, boolean emptyMatches) {
   }

   private static volatile Known known;

   private CrafterEmptyGrid() {
   }

   public static boolean knownNoMatch(RecipeManager manager) {
      Known k = known;
      return k != null && k.manager.get() == manager && !k.emptyMatches;
   }

   public static void learn(RecipeManager manager, boolean matched) {
      Known k = known;
      if (k == null || k.manager.get() != manager) {
         known = new Known(new WeakReference<>(manager), matched);
      } else if (matched && !k.emptyMatches) {
         known = new Known(k.manager, true);
      }
   }
}
