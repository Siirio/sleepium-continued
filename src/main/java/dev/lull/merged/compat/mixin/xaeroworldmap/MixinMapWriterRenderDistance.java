package dev.lull.merged.compat.mixin.xaeroworldmap;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xaero.map.MapWriter;
import xaero.map.gui.GuiMap;

@Mixin(
   value = {MapWriter.class},
   remap = false
)
public abstract class MixinMapWriterRenderDistance {
   @ModifyReturnValue(
      method = {"getWriteDistance"},
      at = {@At("RETURN")},
      require = 0
   )
   private int sleepc$writeWithinRenderDistance(int distance) {
      Minecraft minecraft = Minecraft.getInstance();
      return CompatConfig.xaeroworldmapWriteWithinRenderDistance && !(minecraft.screen instanceof GuiMap)
         ? Math.min(distance, (Integer)minecraft.options.renderDistance().get())
         : distance;
   }
}
