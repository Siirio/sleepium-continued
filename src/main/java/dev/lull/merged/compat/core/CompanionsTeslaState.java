package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class CompanionsTeslaState {
   private static final Set<CompanionsTeslaState.Network> TRACKED = ConcurrentHashMap.newKeySet();
   private static final Set<CompanionsTeslaState.Network> DIRTY = ConcurrentHashMap.newKeySet();
   private static boolean rebuilding;
   private static int pruneTicks;

   private CompanionsTeslaState() {
   }

   public static void track(CompanionsTeslaState.Network network) {
      TRACKED.add(network);
   }

   public static void clear() {
      TRACKED.clear();
      DIRTY.clear();
      rebuilding = false;
      pruneTicks = 0;
   }

   public static boolean defer(CompanionsTeslaState.Network network) {
      if (!rebuilding && CompatConfig.companionsDeferTeslaRebuild
         && !dev.lull.optsupport.BonsArbiter.theirsApplies("companions_tesla_lazy_distances")) {
         DIRTY.add(network);
         return true;
      } else {
         return false;
      }
   }

   public static void serverTick() {
      if (!DIRTY.isEmpty()) {
         rebuilding = true;

         try {
            for (CompanionsTeslaState.Network network : DIRTY) {
               network.sleepc$rebuildNow();
            }
         } finally {
            DIRTY.clear();
            rebuilding = false;
         }
      }

      int interval = CompatConfig.companionsTeslaPruneInterval;
      if (interval > 0 && !TRACKED.isEmpty()) {
         if (++pruneTicks >= interval) {
            pruneTicks = 0;

            for (CompanionsTeslaState.Network network : TRACKED) {
               network.sleepc$dropRemovedBlockEntities();
            }
         }
      }
   }

   public interface Network {
      void sleepc$rebuildNow();

      void sleepc$dropRemovedBlockEntities();
   }
}
