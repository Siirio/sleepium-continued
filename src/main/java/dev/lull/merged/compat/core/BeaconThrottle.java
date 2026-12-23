package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** which game ticks a Library Ferret unbreakable beacon (or a Dreamcatcher) really works; each block keeps its own offset */
public final class BeaconThrottle {
   private BeaconThrottle() {
   }

   public static boolean skip(Level level, BlockPos pos, int interval) {
      if (interval <= 1) {
         return false;
      }

      long offset = pos.getX() * 31L + pos.getY() * 17L + pos.getZ() * 13L;
      return Math.floorMod(level.getGameTime() + offset, (long)interval) != 0L;
   }
}
