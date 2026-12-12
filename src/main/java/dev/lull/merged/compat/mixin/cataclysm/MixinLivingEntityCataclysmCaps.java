package dev.lull.merged.compat.mixin.cataclysm;

import dev.lull.merged.compat.core.CataclysmCapHolder;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntity.class})
public abstract class MixinLivingEntityCataclysmCaps implements CataclysmCapHolder {
   @Unique
   private Object[] sleepc$cataclysmCaps;

   @Override
   public Object sleepc$getCataclysmCap(int index) {
      Object[] slots = this.sleepc$cataclysmCaps;
      return slots == null ? null : slots[index];
   }

   @Override
   public void sleepc$setCataclysmCap(int index, Object value) {
      Object[] slots = this.sleepc$cataclysmCaps;
      if (slots == null) {
         slots = new Object[5];
         this.sleepc$cataclysmCaps = slots;
      }

      slots[index] = value;
   }
}
