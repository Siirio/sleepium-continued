package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.core.CurioPresenceHolder;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntity.class})
public abstract class MixinLivingEntityCurioPresence implements CurioPresenceHolder {
   @Unique
   private Set<Item> sleepc$curioPresence;
   @Unique
   private long sleepc$curioPresenceStamp;
   @Unique
   private Map<Object, ItemStack> sleepc$curioFilterMemo;
   @Unique
   private long sleepc$curioFilterMemoStamp = Long.MIN_VALUE;

   @Override
   public Set<Item> sleepc$curioPresence() {
      return this.sleepc$curioPresence;
   }

   @Override
   public long sleepc$curioPresenceStamp() {
      return this.sleepc$curioPresenceStamp;
   }

   @Override
   public void sleepc$storeCurioPresence(Set<Item> items, long stamp) {
      this.sleepc$curioPresence = items;
      this.sleepc$curioPresenceStamp = stamp;
   }

   @Override
   public void sleepc$invalidateCurioPresence() {
      this.sleepc$curioPresence = null;
      this.sleepc$curioFilterMemo = null;
   }

   @Override
   public Map<Object, ItemStack> sleepc$curioFilterMemo(long stamp) {
      if (this.sleepc$curioFilterMemo == null) {
         this.sleepc$curioFilterMemo = new Reference2ObjectOpenHashMap(8);
         this.sleepc$curioFilterMemoStamp = stamp;
      } else if (this.sleepc$curioFilterMemoStamp != stamp) {
         this.sleepc$curioFilterMemo.clear();
         this.sleepc$curioFilterMemoStamp = stamp;
      }

      return this.sleepc$curioFilterMemo;
   }
}
