package dev.lull.merged.compat.mixin.biomeswevegone;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BwgTerrainChunkFilter;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"net.potionstudios.biomeswevegone.world.level.levelgen.customterrain.CragGardenExtension"},
   remap = false
)
public abstract class MixinCragGardenExtension {
   @Inject(
      method = {"runCragGardenExtension"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipChunksWithoutCragGardens(
      Function<BlockPos, Holder<Biome>> biomeGetter,
      ChunkAccess chunk,
      long worldSeed,
      NoiseParameters noiseParameters,
      NoiseParameters cliffSpacingParams,
      CallbackInfo ci
   ) {
      if (CompatConfig.biomeswevegoneSkipForeignChunkTerrain && !BwgTerrainChunkFilter.hasCragGardens(chunk)) {
         ci.cancel();
      }
   }
}
