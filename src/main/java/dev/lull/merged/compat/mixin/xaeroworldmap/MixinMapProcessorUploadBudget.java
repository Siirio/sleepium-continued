package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import xaero.map.MapProcessor;
import xaero.map.gui.GuiMap;

@Mixin(
   value = {MapProcessor.class},
   remap = false
)
public abstract class MixinMapProcessorUploadBudget {
   @ModifyConstant(
      method = {"onRenderProcess"},
      constant = {@Constant(
         longValue = 3000000L
      )},
      require = 0
   )
   private long sleepc$shrinkUploadHeadroom(long stock) {
      return Minecraft.getInstance().screen instanceof GuiMap ? stock : CompatConfig.xaeroworldmapUploadHeadroomMicros * 1000L;
   }
}
