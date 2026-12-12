package dev.lull.merged.compat.mixin.celestisynth;

import dev.lull.merged.compat.core.CelestisynthCapHolder;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({LivingEntity.class})
public abstract class MixinLivingEntityCsCap implements CelestisynthCapHolder {
   @Unique
   private Object sleepc$csCap;

   @Override
   public Object sleepc$getCsCap() {
      return this.sleepc$csCap;
   }

   @Override
   public void sleepc$setCsCap(Object value) {
      this.sleepc$csCap = value;
   }
}
