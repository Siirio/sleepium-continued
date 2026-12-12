package dev.lull.merged.compat.mixin.elysiumapi;

import dev.lull.merged.compat.core.ElysiumSoundHolder;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Block.class})
public abstract class MixinBlockSoundTransformerCache implements ElysiumSoundHolder {
   @Unique
   private volatile Object sleepc$elysiumSound;

   @Override
   public Object sleepc$getElysiumSound() {
      return this.sleepc$elysiumSound;
   }

   @Override
   public void sleepc$setElysiumSound(Object entry) {
      this.sleepc$elysiumSound = entry;
   }
}
