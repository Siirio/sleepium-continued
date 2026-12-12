package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.core.XaeroTileRefresh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import xaero.map.region.MapTileChunk;

@Mixin(
   value = {MapTileChunk.class},
   remap = false
)
public abstract class MixinMapTileChunkRefreshTime implements XaeroTileRefresh {
   @Unique
   private long sleepc$refreshed;

   @Override
   public long sleepc$refreshed() {
      return this.sleepc$refreshed;
   }

   @Override
   public void sleepc$refreshed(long millis) {
      this.sleepc$refreshed = millis;
   }
}
