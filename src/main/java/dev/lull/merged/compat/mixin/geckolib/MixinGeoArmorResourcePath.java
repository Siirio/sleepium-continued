package dev.lull.merged.compat.mixin.geckolib;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ArmorPathCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.renderer.layer.ItemArmorGeoLayer;

@Mixin(
   value = {ItemArmorGeoLayer.class},
   remap = false
)
public abstract class MixinGeoArmorResourcePath {
   @WrapOperation(
      method = {"getVanillaArmorResource"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"
      )},
      require = 0
   )
   private String sleepc$cachedArmorPath(String format, Object[] args, Operation<String> original) {
      if (!CompatConfig.forgeArmorTexturePathCache) {
         return (String)original.call(new Object[]{format, args});
      } else {
         String cached = ArmorPathCache.get(null, format, args);
         return cached != null ? cached : ArmorPathCache.put(null, format, args, (String)original.call(new Object[]{format, args}));
      }
   }
}
