package dev.lull.merged.compat.mixin.etf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import traben.entity_texture_features.features.ETFManager;
import traben.entity_texture_features.features.texture_handlers.ETFTexture;

@Mixin(
   value = {ETFManager.class},
   remap = false
)
public abstract class MixinEtfTextureMemo {
   @Unique
   private final ConcurrentHashMap<ResourceLocation, ETFTexture> sleepc$textures = new ConcurrentHashMap<>();

   @WrapMethod(
      method = {"getOrCreateETFTexture"},
      require = 0
   )
   private ETFTexture sleepc$memoTexture(ResourceLocation id, Operation<ETFTexture> original) {
      if (CompatConfig.etfTextureMemo && id != null) {
         ETFTexture texture = this.sleepc$textures.get(id);
         if (texture != null) {
            return texture;
         } else {
            texture = (ETFTexture)original.call(new Object[]{id});
            if (texture != null) {
               if (this.sleepc$textures.size() >= 8192) {
                  this.sleepc$textures.clear();
               }

               this.sleepc$textures.put(id, texture);
            }

            return texture;
         }
      } else {
         return (ETFTexture)original.call(new Object[]{id});
      }
   }
}
