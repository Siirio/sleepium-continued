package dev.lull.merged.compat.mixin.alexscaves;

import com.bawnorton.mixinsquared.TargetHandler;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CaveBiomeGate;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {MultiNoiseBiomeSource.class},
   priority = 1500
)
public abstract class MixinACSkipUnlistedDimensions {
   @Unique
   private ResourceKey<Level> sleepc$dimension;

   @Inject(
      method = {"setLastSampledDimension"},
      at = {@At("HEAD")},
      require = 0,
      remap = false
   )
   private void sleepc$rememberDimension(ResourceKey<Level> dimension, CallbackInfo ci) {
      this.sleepc$dimension = dimension;
   }

   @TargetHandler(
      mixin = "com.github.alexmodguy.alexscaves.mixin.MultiNoiseBiomeSourceMixin",
      name = "citadel_getNoiseBiomeCoords"
   )
   @Inject(
      method = {"@MixinSquared:Handler"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0,
      remap = false
   )
   private void sleepc$skipUnlistedDimension(int x, int y, int z, Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir, CallbackInfo ci) {
      if (CompatConfig.alexscavesSkipUnlistedDimensionHook && CaveBiomeGate.dimensionUnlisted(this.sleepc$dimension)) {
         ci.cancel();
      }
   }
}
