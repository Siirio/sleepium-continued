package dev.lull.merged.compat.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockStateKeyCache {
   private static final int LIMIT = 4096;
   private static final Map<BlockState, String> CACHE = new ConcurrentHashMap<>();

   private BlockStateKeyCache() {
   }

   public static String lookup(BlockState state) {
      return state == null ? null : CACHE.get(state);
   }

   public static void store(BlockState state, String key) {
      if (state != null && key != null) {
         if (CACHE.size() >= 4096) {
            CACHE.clear();
         }

         CACHE.put(state, key);
      }
   }
}
