package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import java.lang.reflect.Field;
import java.util.Map;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppingEvent;

public final class AlexsMobsLevelMaps {
   private static final String WORLD_DATA_CLASS = "com.github.alexthe666.alexsmobs.world.AMWorldData";
   private static final String SERVER_EVENTS_CLASS = "com.github.alexthe666.alexsmobs.event.ServerEvents";
   private static boolean armed;

   private AlexsMobsLevelMaps() {
   }

   public static void arm() {
      if (!armed) {
         synchronized (AlexsMobsLevelMaps.class) {
            if (!armed) {
               armed = true;
               MinecraftForge.EVENT_BUS.addListener(AlexsMobsLevelMaps::onServerStopping);
            }
         }
      }
   }

   private static void onServerStopping(ServerStoppingEvent event) {
      if (CompatConfig.alexsmobsReleaseLevelMaps) {
         clear("com.github.alexthe666.alexsmobs.world.AMWorldData", "dataMap");
         clear("com.github.alexthe666.alexsmobs.event.ServerEvents", "BEACHED_CACHALOT_WHALE_SPAWNER_MAP");
      }
   }

   private static void clear(String className, String fieldName) {
      try {
         Field field = Class.forName(className).getDeclaredField(fieldName);
         field.setAccessible(true);
         if (field.get(null) instanceof Map<?, ?> map) {
            map.clear();
         }
      } catch (Throwable var5) {
      }
   }
}
