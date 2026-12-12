package dev.lull.merged.compat.core;

import dev.shadowsoffire.placebo.events.GetEnchantmentLevelEvent;
import java.util.Collections;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.ListenerList;
import net.minecraftforge.eventbus.api.EventPriority;

public final class PlaceboEnchantEventProbe {
   private static final ListenerList LIST = resolveList();
   private static final int BUS_ID = LIST == null ? -1 : resolveBusId(LIST);

   private PlaceboEnchantEventProbe() {
   }

   public static boolean hasListeners() {
      return BUS_ID < 0 || LIST.getListeners(BUS_ID).length != 0;
   }

   private static ListenerList resolveList() {
      try {
         return new GetEnchantmentLevelEvent(ItemStack.EMPTY, Collections.emptyMap()).getListenerList();
      } catch (Throwable var1) {
         return null;
      }
   }

   private static int resolveBusId(ListenerList list) {
      Consumer<GetEnchantmentLevelEvent> probe = event -> {};
      int found = -1;

      int var19;
      try {
         MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, GetEnchantmentLevelEvent.class, probe);

         try {
            int id = 0;

            while (true) {
               if (list.getListeners(id).length != 0) {
                  if (found != -1) {
                     return -1;
                  }

                  found = id;
               }

               id++;
            }
         } catch (IndexOutOfBoundsException var16) {
            var19 = found;
         }
      } catch (Throwable var17) {
         return -1;
      } finally {
         try {
            MinecraftForge.EVENT_BUS.unregister(probe);
         } catch (Throwable var15) {
         }
      }

      return var19;
   }
}
