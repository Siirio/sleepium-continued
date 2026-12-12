package dev.lull.merged.compat.mixin.xaeroworldmap;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.MapProcessor;
import xaero.map.MapWriter;
import xaero.map.gui.GuiMap;

@Mixin(
   value = {MapWriter.class},
   remap = false
)
public abstract class MixinMapWriterSkipBudget {
   @Shadow
   private MapProcessor mapProcessor;
   @Unique
   private long sleepc$lastPass;
   @Unique
   private int sleepc$skipsLeft;

   @Inject(
      method = {"onRender"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$refillSkips(CallbackInfo ci) {
      int perMilli = CompatConfig.xaeroworldmapSkippedChunksPerMilli;
      long now = System.nanoTime();
      double millis = (now - this.sleepc$lastPass) / 1000000.0;
      this.sleepc$lastPass = now;
      this.sleepc$skipsLeft = perMilli > 0 && !(Minecraft.getInstance().screen instanceof GuiMap) && !this.mapProcessor.isForceFastWritingConfig()
         ? (int)Mth.clamp(millis * perMilli, 32.0, 800.0)
         : Integer.MAX_VALUE;
   }

   @ModifyExpressionValue(
      method = {"onRender"},
      at = {@At(
         value = "INVOKE",
         target = "Lxaero/map/MapWriter;writeMap(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Registry;DDDLnet/minecraft/core/Registry;Lxaero/map/biome/BiomeColorCalculator;Lxaero/map/region/OverlayManager;ZZZZZLnet/minecraft/core/BlockPos$MutableBlockPos;Lxaero/map/biome/BlockTintProvider;ILxaero/map/region/MapUpdateFastConfig;)Z"
      )},
      require = 0
   )
   private boolean sleepc$countSkippedChunk(boolean skipped) {
      return skipped && --this.sleepc$skipsLeft > 0;
   }
}
