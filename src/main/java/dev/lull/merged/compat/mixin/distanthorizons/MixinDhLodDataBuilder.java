package dev.lull.merged.compat.mixin.distanthorizons;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.DhChunkBiomeMemo;
import com.seibel.distanthorizons.core.dataObjects.transformers.LodDataBuilder;
import com.seibel.distanthorizons.core.wrapperInterfaces.chunk.IChunkWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IBiomeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {LodDataBuilder.class},
   remap = false
)
public abstract class MixinDhLodDataBuilder {
   @WrapOperation(
      method = {"createFromChunk"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/seibel/distanthorizons/core/wrapperInterfaces/chunk/IChunkWrapper;getBiome(III)Lcom/seibel/distanthorizons/core/wrapperInterfaces/world/IBiomeWrapper;"
      )},
      require = 0
   )
   private static IBiomeWrapper sleepc$memoQuartBiome(IChunkWrapper chunkWrapper, int relX, int relY, int relZ, Operation<IBiomeWrapper> original) {
      if (!CompatConfig.distanthorizonsCacheChunkBiomeLookup) {
         return (IBiomeWrapper)original.call(new Object[]{chunkWrapper, relX, relY, relZ});
      } else {
         DhChunkBiomeMemo memo = DhChunkBiomeMemo.local();
         IBiomeWrapper cached = memo.tryGet(chunkWrapper, relX, relY, relZ);
         if (cached != null) {
            return cached;
         } else {
            IBiomeWrapper biome = (IBiomeWrapper)original.call(new Object[]{chunkWrapper, relX, relY, relZ});
            if (biome != null) {
               memo.put(chunkWrapper, relX, relY, relZ, biome);
            }

            return biome;
         }
      }
   }
}
