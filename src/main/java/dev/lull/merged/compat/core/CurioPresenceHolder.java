package dev.lull.merged.compat.core;

import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public interface CurioPresenceHolder {
   Set<Item> sleepc$curioPresence();

   long sleepc$curioPresenceStamp();

   void sleepc$storeCurioPresence(Set<Item> var1, long var2);

   void sleepc$invalidateCurioPresence();

   Map<Object, ItemStack> sleepc$curioFilterMemo(long var1);
}
