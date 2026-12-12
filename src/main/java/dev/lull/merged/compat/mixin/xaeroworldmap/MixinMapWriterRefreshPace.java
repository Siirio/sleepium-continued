package dev.lull.merged.compat.mixin.xaeroworldmap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.XaeroTileRefresh;
import net.minecraft.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xaero.map.MapWriter;
import xaero.map.region.MapTileChunk;

@Mixin(
   value = {MapWriter.class},
   remap = false
)
public abstract class MixinMapWriterRefreshPace {
   @WrapOperation(
      method = {"writeChunk"},
      at = {@At(
         value = "INVOKE",
         target = "Lxaero/map/region/MapTileChunk;wasChanged()Z",
         ordinal = 0
      )},
      require = 0
   )
   private boolean sleepc$paceRefresh(MapTileChunk chunk, Operation<Boolean> original) {
      if (!(Boolean)original.call(new Object[]{chunk})) {
         return false;
      } else {
         int pace = CompatConfig.xaeroworldmapTileRefreshMillis;
         if (pace > 0) {
            XaeroTileRefresh refresh = (XaeroTileRefresh)chunk;
            long now = Util.getMillis();
            if (now - refresh.sleepc$refreshed() < pace) {
               return false;
            }

            refresh.sleepc$refreshed(now);
         }

         return true;
      }
   }
}
