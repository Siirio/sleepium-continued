package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import java.lang.reflect.Method;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class LeakTrackerPruner {
   private static final Logger LOGGER = LogManager.getLogger("sleepium/compat");
   private static final long PERIOD_SECONDS = 5L;

   private LeakTrackerPruner() {
   }

   public static void register() {
      Method prune;
      try {
         prune = Class.forName("dev.uncandango.alltheleaks.mixin.Trackable").getMethod("clearNullReferences");
      } catch (Throwable var2) {
         LOGGER.warn("All The Leaks tracker not found, dead reference pruning is off", var2);
         return;
      }

      ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
         Thread thread = new Thread(runnable, "CoO leak tracker pruner");
         thread.setDaemon(true);
         thread.setPriority(1);
         return thread;
      });
      executor.scheduleWithFixedDelay(() -> {
         if (CompatConfig.alltheleaksPruneDeadReferences) {
            try {
               prune.invoke(null);
            } catch (Throwable var3) {
               LOGGER.warn("Pruning All The Leaks tracker failed, stopping", var3);
               executor.shutdown();
            }
         }
      }, 5L, 5L, TimeUnit.SECONDS);
   }
}
