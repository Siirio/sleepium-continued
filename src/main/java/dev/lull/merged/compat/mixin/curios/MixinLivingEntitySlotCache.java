package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.core.EntitySlotCacheHolder;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntity.class})
public abstract class MixinLivingEntitySlotCache implements EntitySlotCacheHolder {
   @Unique
   private int sleepc$slotCacheGen;
   @Unique
   private boolean sleepc$slotCacheHasSlots;

   @Override
   public int sleepc$slotCacheGeneration() {
      return this.sleepc$slotCacheGen;
   }

   @Override
   public boolean sleepc$slotCacheValue() {
      return this.sleepc$slotCacheHasSlots;
   }

   @Override
   public void sleepc$storeSlotCache(int generation, boolean value) {
      this.sleepc$slotCacheHasSlots = value;
      this.sleepc$slotCacheGen = generation;
   }
}
