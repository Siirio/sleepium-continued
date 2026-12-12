package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.XaeroEmptyHeights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xaero.map.misc.ConsistentBitArray;
import xaero.map.region.texture.RegionTexture;

@Mixin(
   value = {RegionTexture.class},
   remap = false
)
public abstract class MixinRegionTextureLazyHeights {
   @Redirect(
      method = {"<init>"},
      at = @At(
         value = "NEW",
         target = "(II)Lxaero/map/misc/ConsistentBitArray;"
      ),
      require = 0
   )
   private ConsistentBitArray sleepc$sharedEmptyHeights(int bitsPerEntry, int entries) {
      return CompatConfig.xaeroworldmapLazyTileHeights && bitsPerEntry == 13 && entries == 4096
         ? new ConsistentBitArray(bitsPerEntry, entries, XaeroEmptyHeights.SHARED)
         : new ConsistentBitArray(bitsPerEntry, entries);
   }
}
