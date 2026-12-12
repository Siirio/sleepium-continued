package dev.lull.merged.compat.core;

import java.util.function.Consumer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.ListenerList;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventListenerHelper;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventListener;

public final class LionfishEventProbe {
   private static final int MAX_BUSES = 1024;
   private static final int BUS_ID = resolveBusId();

   private LionfishEventProbe() {
   }

   public static ListenerList listOf(Class<? extends Event> type) {
      try {
         return EventListenerHelper.getListenerList(type);
      } catch (Throwable var2) {
         return null;
      }
   }

   public static IEventListener[] listeners(ListenerList list) {
      if (list != null && BUS_ID >= 0) {
         try {
            return list.getListeners(BUS_ID);
         } catch (Throwable var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean hasListeners(ListenerList list) {
      if (list != null && BUS_ID >= 0) {
         try {
            return list.getListeners(BUS_ID).length != 0;
         } catch (Throwable var2) {
            return true;
         }
      } else {
         return true;
      }
   }

   private static int resolveBusId() {
      ListenerList list = listOf(LionfishEventProbe.ProbeEvent.class);
      if (list == null) {
         return -1;
      } else {
         Consumer<LionfishEventProbe.ProbeEvent> probe = event -> {};

         try {
            int[] before = counts(list);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LionfishEventProbe.ProbeEvent.class, probe);
            int[] after = counts(list);
            int found = -1;

            for (int id = 0; id < after.length; id++) {
               int previous = id < before.length ? before[id] : 0;
               if (after[id] != previous) {
                  if (found != -1) {
                     return -1;
                  }

                  found = id;
               }
            }

            return found;
         } catch (Throwable var18) {
            return -1;
         } finally {
            try {
               MinecraftForge.EVENT_BUS.unregister(probe);
            } catch (Throwable var17) {
            }
         }
      }
   }

   private static int[] counts(ListenerList list) {
      int[] scratch = new int[1024];
      int size = 0;

      try {
         while (size < 1024) {
            scratch[size] = list.getListeners(size).length;
            size++;
         }
      } catch (IndexOutOfBoundsException var4) {
      }

      int[] result = new int[size];
      System.arraycopy(scratch, 0, result, 0, size);
      return result;
   }

   public static final class ProbeEvent extends Event {
   }
}
