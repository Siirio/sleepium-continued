package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class ChimesPhantomScan {
   private ChimesPhantomScan() {
   }

   public static boolean skip(Level level, BlockPos pos) {
      if (level == null || pos == null) {
         return false;
      } else if (level.isClientSide) {
         return CompatConfig.chimesSkipClientPhantomScan;
      } else {
         int interval = CompatConfig.chimesPhantomScanInterval;
         if (interval <= 1) {
            return false;
         } else {
            long key = pos.asLong();
            int salt = (int)(key ^ key >>> 32);
            return Math.floorMod(level.getGameTime() + salt, (long)interval) != 0L;
         }
      }
   }
}
