package dev.lull.merged.compat.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** one log line per mod patch, the first time it takes effect in a running game */
public final class PatchLog {
   private static final Logger LOGGER = LogManager.getLogger("sleepium/compat");
   private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

   private PatchLog() {
   }

   public static void applied(String patch, String what) {
      if (SEEN.add(patch)) {
         LOGGER.info("Sleepium compat: {} is active ({})", patch, what);
      }
   }
}
