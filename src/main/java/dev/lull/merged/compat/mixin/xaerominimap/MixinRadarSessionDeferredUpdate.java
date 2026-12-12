package dev.lull.merged.compat.mixin.xaerominimap;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.FrameDeferred;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import xaero.common.HudMod;
import xaero.hud.minimap.common.config.option.MinimapProfiledConfigOptions;
import xaero.hud.minimap.radar.RadarSession;
import xaero.hud.minimap.radar.state.RadarList;

@Mixin(
   value = {RadarSession.class},
   remap = false
)
public abstract class MixinRadarSessionDeferredUpdate {
   @Unique
   private boolean sleepc$cleared;

   @WrapMethod(
      method = {"update"}
   )
   private void sleepc$deferRadarUpdate(ClientLevel world, Entity renderEntity, Player player, Operation<Void> original) {
      if (CompatConfig.xaeroMinimapSkipHiddenRadar
         && Minecraft.getInstance().screen == null
         && !(Boolean)HudMod.INSTANCE.getHudConfigs().getClientConfigManager().getEffective(MinimapProfiledConfigOptions.DISPLAY_MINIMAP)) {
         if (!this.sleepc$cleared) {
            ((RadarSession)(Object)this).getState().getRadarLists().forEach(RadarList::clearEntities);
            this.sleepc$cleared = true;
         }
      } else {
         this.sleepc$cleared = false;
         if (CompatConfig.xaeroMinimapDeferRadarUpdate && FrameDeferred.ticking()) {
            FrameDeferred.defer(Minecraft.getInstance().level, () -> original.call(new Object[]{world, renderEntity, player}));
         } else {
            original.call(new Object[]{world, renderEntity, player});
         }
      }
   }
}
