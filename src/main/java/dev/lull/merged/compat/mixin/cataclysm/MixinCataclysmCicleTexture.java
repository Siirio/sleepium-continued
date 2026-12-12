package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.client.render.layer.Maledictus_Cicle_Layer;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {Maledictus_Cicle_Layer.class},
   remap = false
)
public abstract class MixinCataclysmCicleTexture {
   @Unique
   private static final ResourceLocation sleepc$RING = new ResourceLocation("cataclysm", "textures/particle/ring_1.png");

   @Redirect(
      method = {"rendercicle"},
      at = @At(
         value = "NEW",
         target = "(Ljava/lang/String;Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"
      ),
      require = 0
   )
   private ResourceLocation sleepc$sharedRing(String namespace, String path) {
      return CompatConfig.cataclysmCacheCicleTexture && "cataclysm".equals(namespace) && "textures/particle/ring_1.png".equals(path)
         ? sleepc$RING
         : new ResourceLocation(namespace, path);
   }
}
