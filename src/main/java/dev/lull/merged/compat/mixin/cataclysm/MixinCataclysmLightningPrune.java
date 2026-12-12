package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.client.render.entity.Boltstrike_Renderer;
import com.github.L_Ender.cataclysm.client.render.entity.Death_Laser_beam_Renderer;
import com.github.L_Ender.cataclysm.client.render.etc.LightningRender;
import com.github.L_Ender.cataclysm.client.render.layer.Maledictus_Cicle_Layer;
import com.github.L_Ender.cataclysm.client.render.layer.Scylla_Anchor_Layer;
import com.github.L_Ender.cataclysm.client.render.layer.Scylla_Eye_Spark_Layer;
import dev.lull.merged.compat.CompatConfig;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Boltstrike_Renderer.class, Death_Laser_beam_Renderer.class, Maledictus_Cicle_Layer.class, Scylla_Anchor_Layer.class, Scylla_Eye_Spark_Layer.class},
   remap = false
)
public abstract class MixinCataclysmLightningPrune {
   @Shadow(
      remap = false
   )
   private Map<UUID, LightningRender> lightningRenderMap;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$pruneLightning(CallbackInfo ci) {
      Map<UUID, LightningRender> map = this.lightningRenderMap;
      if (CompatConfig.cataclysmPruneLightningRenders && map != null && !map.isEmpty()) {
         Level current = Minecraft.getInstance().level;
         Iterator<LightningRender> renders = map.values().iterator();

         while (renders.hasNext()) {
            if (sleepc$stale(((CataclysmLightningRenderAccessor)(Object)renders.next()).sleepc$boltOwners(), current)) {
               renders.remove();
            }
         }
      }
   }

   @Unique
   private static boolean sleepc$stale(Map<Object, ?> owners, Level current) {
      if (owners.isEmpty()) {
         return false;
      } else {
         Iterator var2 = owners.keySet().iterator();

         while (var2.hasNext()) {
            if (!(var2.next() instanceof Entity entity) || !entity.isRemoved() && entity.level() == current) {
               return false;
            }
         }

         return true;
      }
   }
}
