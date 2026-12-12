package dev.lull.merged.compat.mixin.elysiumapi;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ClimateSampleMemo;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({Sampler.class})
public abstract class MixinClimateSampler {
   @Shadow
   @Final
   private DensityFunction temperature;
   @Shadow
   @Final
   private DensityFunction humidity;
   @Shadow
   @Final
   private DensityFunction continentalness;
   @Shadow
   @Final
   private DensityFunction erosion;
   @Shadow
   @Final
   private DensityFunction depth;
   @Shadow
   @Final
   private DensityFunction weirdness;

   @Overwrite
   public TargetPoint sample(int x, int y, int z) {
      ClimateSampleMemo memo = !CompatConfig.elysiumapiMemoClimateSample && !CompatConfig.alexscavesMemoClimateSample ? null : ClimateSampleMemo.get();
      if (memo != null) {
         TargetPoint hit = memo.lookup(this, x, y, z);
         if (hit != null) {
            return hit;
         }
      }

      SinglePointContext context = new SinglePointContext(QuartPos.toBlock(x), QuartPos.toBlock(y), QuartPos.toBlock(z));
      TargetPoint value = Climate.target(
         (float)this.temperature.compute(context),
         (float)this.humidity.compute(context),
         (float)this.continentalness.compute(context),
         (float)this.erosion.compute(context),
         (float)this.depth.compute(context),
         (float)this.weirdness.compute(context)
      );
      if (memo != null) {
         memo.store(this, x, y, z, value);
      }

      return value;
   }
}
