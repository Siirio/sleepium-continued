package dev.lull.merged.compat.mixin.distanthorizons;

import com.seibel.distanthorizons.core.dataObjects.BlockBiomeWrapperPair;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IBiomeWrapper;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {BlockBiomeWrapperPair.class},
   remap = false
)
public interface DhBlockBiomePairAccessor {
   @Accessor("CACHED_PAIR_BY_BIOME_BY_BLOCK")
   static ConcurrentHashMap<IBlockStateWrapper, ConcurrentHashMap<IBiomeWrapper, BlockBiomeWrapperPair>> sleepc$pairCache() {
      throw new AssertionError();
   }
}
