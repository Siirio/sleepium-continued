package dev.lull.merged.compat.core;

import com.github.alexthe666.citadel.ServerProxy;
import dev.lull.merged.compat.CompatConfig;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;

/** Drops what would keep a stopped server in memory. */
public final class ClientLevelRelease {
   private static final Map<Object, String> SERVER_HOLDERS = Collections.synchronizedMap(new WeakHashMap<>());

   private ClientLevelRelease() {
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(ClientLevelRelease::onServerStopped);
   }

   public static void trackServerHolder(Object holder, String field) {
      SERVER_HOLDERS.put(holder, field);
   }

   private static void onServerStopped(ServerStoppedEvent event) {
      if (!CompatConfig.releaseStoppedServer) {
         return;
      }

      if (ModList.get().isLoaded("citadel")) {
         ServerProxy.setMinecraftServer(null);
      }

      Object[] holders;
      synchronized (SERVER_HOLDERS) {
         holders = SERVER_HOLDERS.entrySet().toArray();
      }

      for (Object holder : holders) {
         Map.Entry<?, ?> entry = (Map.Entry<?, ?>)holder;
         Object owner = entry.getKey();
         if (owner != null) {
            try {
               Field field = owner.getClass().getDeclaredField((String)entry.getValue());
               field.setAccessible(true);
               field.set(owner, null);
            } catch (RuntimeException | ReflectiveOperationException e) {
               // that holder keeps its reference
            }
         }
      }
   }
}
