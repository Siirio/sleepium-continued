package dev.lull.merged.compat.mixin.cataclysm;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Entity.class})
public interface MixinCataclysmEntityAccessor {
   @Accessor("dimensions")
   EntityDimensions sleepc$dimensions();

   @Accessor("random")
   RandomSource sleepc$random();
}
