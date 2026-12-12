package dev.lull.merged.compat.mixin.immersiveweathering;

import dev.lull.merged.compat.core.ImmersiveWeatheringGrowthHolder;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Block.class})
public abstract class MixinBlockGrowthPlan implements ImmersiveWeatheringGrowthHolder {
   @Unique
   private Object sleepc$growthPlan;

   @Override
   public Object sleepc$getGrowthPlan() {
      return this.sleepc$growthPlan;
   }

   @Override
   public void sleepc$setGrowthPlan(Object plan) {
      this.sleepc$growthPlan = plan;
   }
}
