package dev.lull.merged.compat.mixin.xaerominimap;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.graphics.CustomVertexConsumers;
import xaero.common.minimap.MinimapProcessor;
import xaero.common.minimap.render.MinimapFBORenderer;
import xaero.hud.minimap.module.MinimapSession;

@Mixin(
   value = {MinimapFBORenderer.class},
   remap = false
)
public abstract class MixinMinimapFBORenderer {
   @Unique
   private long sleepc$lastFboRender;

   @Inject(
      method = {"renderChunksToFBO"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$capMinimapRenderRate(
      MinimapSession minimapSession,
      GuiGraphics guiGraphics,
      MinimapProcessor minimap,
      Vec3 renderPos,
      ResourceKey<Level> mapDimension,
      double mapDimensionScale,
      int viewW,
      float partial,
      int level,
      boolean useWorldMap,
      boolean lockedNorth,
      int shape,
      double ps,
      double pc,
      boolean cave,
      CustomVertexConsumers cvc,
      CallbackInfo ci
   ) {
      int cap = CompatConfig.xaeroMinimapRenderFpsCap;
      if (cap > 0) {
         long now = Util.getMillis();
         if (this.sleepc$lastFboRender != 0L && now - this.sleepc$lastFboRender < 1000L / cap) {
            ci.cancel();
         } else {
            this.sleepc$lastFboRender = now;
         }
      }
   }
}
