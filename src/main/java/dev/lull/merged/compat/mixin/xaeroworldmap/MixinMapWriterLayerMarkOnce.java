package dev.lull.merged.compat.mixin.xaeroworldmap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.CompatConfig;
import java.util.function.BiConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.MapWriter;
import xaero.map.region.LayeredRegionManager;
import xaero.map.region.MapLayer;

@Mixin(
   value = {MapWriter.class},
   remap = false
)
public abstract class MixinMapWriterLayerMarkOnce {
   @Unique
   private int sleepc$pass;
   @Unique
   private int sleepc$markedPass = -1;
   @Unique
   private LayeredRegionManager sleepc$markedManager;
   @Unique
   private int sleepc$markedLayer;
   @Unique
   private int sleepc$markedX;
   @Unique
   private int sleepc$markedZ;

   @Inject(
      method = {"onRender"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$nextPass(CallbackInfo ci) {
      this.sleepc$pass++;
   }

   @WrapOperation(
      method = {"writeChunk"},
      at = {@At(
         value = "INVOKE",
         target = "Lxaero/map/region/LayeredRegionManager;applyToEachLoadedLayer(Ljava/util/function/BiConsumer;)V"
      )},
      require = 0
   )
   private void sleepc$markOtherLayersOnce(
      LayeredRegionManager manager,
      BiConsumer<Integer, MapLayer> consumer,
      Operation<Void> original,
      @Local(argsOnly = true,ordinal = 3) int layer,
      @Local(argsOnly = true,ordinal = 4) int tileChunkX,
      @Local(argsOnly = true,ordinal = 5) int tileChunkZ
   ) {
      if (!CompatConfig.xaeroworldmapMarkLayersOnce) {
         original.call(new Object[]{manager, consumer});
      } else {
         int regionX = tileChunkX >> 3;
         int regionZ = tileChunkZ >> 3;
         if (this.sleepc$markedPass != this.sleepc$pass
            || this.sleepc$markedManager != manager
            || this.sleepc$markedLayer != layer
            || this.sleepc$markedX != regionX
            || this.sleepc$markedZ != regionZ) {
            original.call(new Object[]{manager, consumer});
            this.sleepc$markedPass = this.sleepc$pass;
            this.sleepc$markedManager = manager;
            this.sleepc$markedLayer = layer;
            this.sleepc$markedX = regionX;
            this.sleepc$markedZ = regionZ;
         }
      }
   }
}
