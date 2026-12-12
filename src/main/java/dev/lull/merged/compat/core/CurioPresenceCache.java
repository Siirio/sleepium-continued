package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.Collections;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioChangeEvent;
import top.theillusivec4.curios.api.event.CurioEquipEvent;
import top.theillusivec4.curios.api.event.CurioUnequipEvent;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class CurioPresenceCache {
   private static final Set<Item> NO_INVENTORY = Collections.unmodifiableSet(new ReferenceOpenHashSet(0));
   private static volatile long slotsEpoch;

   private CurioPresenceCache() {
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(CurioPresenceCache::onCurioChanged);
      MinecraftForge.EVENT_BUS.addListener(CurioPresenceCache::onCurioEquip);
      MinecraftForge.EVENT_BUS.addListener(CurioPresenceCache::onCurioUnequip);
      MinecraftForge.EVENT_BUS.addListener(CurioPresenceCache::onDatapackSync);
   }

   private static void onDatapackSync(OnDatapackSyncEvent event) {
      if (event.getPlayer() == null) {
         slotsEpoch++;
      }
   }

   private static void onCurioChanged(CurioChangeEvent event) {
      invalidate(event.getEntity());
   }

   private static void onCurioEquip(CurioEquipEvent event) {
      invalidate(event.getEntity());
   }

   private static void onCurioUnequip(CurioUnequipEvent event) {
      invalidate(event.getEntity());
   }

   public static void invalidate(LivingEntity entity) {
      if (entity instanceof CurioPresenceHolder holder) {
         holder.sleepc$invalidateCurioPresence();
      }
   }

   public static boolean mayHaveEquipped(LivingEntity entity, Item item) {
      if (item == null) {
         return true;
      } else {
         Set<Item> equipped = equippedItems(entity);
         return equipped == null || equipped.contains(item);
      }
   }

   public static Boolean equippedInstanceOf(LivingEntity entity, Class<?> type) {
      if (type == null) {
         return null;
      } else {
         Set<Item> equipped = equippedItems(entity);
         if (equipped == null) {
            return null;
         } else {
            for (Item item : equipped) {
               if (type.isInstance(item)) {
                  return Boolean.TRUE;
               }
            }

            return Boolean.FALSE;
         }
      }
   }

   public static Set<Item> equippedItems(LivingEntity entity) {
      if (!(entity instanceof CurioPresenceHolder holder)) {
         return null;
      } else {
         long stamp = entity.tickCount;
         long noInventoryStamp = -1L - slotsEpoch;
         Set<Item> cached = holder.sleepc$curioPresence();
         if (cached != null) {
            long cachedStamp = holder.sleepc$curioPresenceStamp();
            if (cachedStamp == stamp || cachedStamp == noInventoryStamp) {
               return cached;
            }
         }

         Set<Item> built = build(entity);
         if (built != null) {
            boolean lasting = (built == NO_INVENTORY || CompatConfig.curiosLastingMobPresence) && !(entity instanceof Player) && !entity.level().isClientSide;
            holder.sleepc$storeCurioPresence(built, lasting ? noInventoryStamp : stamp);
         }

         return built;
      }
   }

   private static Set<Item> build(LivingEntity entity) {
      ICuriosItemHandler handler = (ICuriosItemHandler)CuriosApi.getCuriosInventory(entity).orElse(null);
      if (handler == null) {
         return NO_INVENTORY;
      } else {
         Set<Item> items = null;

         try {
            for (ICurioStacksHandler stacksHandler : handler.getCurios().values()) {
               IDynamicStackHandler stackHandler = stacksHandler.getStacks();
               int i = 0;

               for (int slots = stackHandler.getSlots(); i < slots; i++) {
                  ItemStack stack = stackHandler.getStackInSlot(i);
                  if (!stack.isEmpty()) {
                     if (items == null) {
                        items = new ReferenceOpenHashSet(8);
                     }

                     items.add(stack.getItem());
                  }
               }
            }
         } catch (RuntimeException var9) {
            return null;
         }

         return items == null ? Collections.emptySet() : items;
      }
   }
}
