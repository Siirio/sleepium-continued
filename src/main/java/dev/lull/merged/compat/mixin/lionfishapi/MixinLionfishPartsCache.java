package dev.lull.merged.compat.mixin.lionfishapi;

import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedEntityModel;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import dev.lull.merged.compat.CompatConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {AdvancedEntityModel.class},
   remap = false
)
public abstract class MixinLionfishPartsCache {
   @Unique
   private Iterable<AdvancedModelBox> sleepc$parts;
   @Unique
   private boolean sleepc$foreign;

   @Redirect(
      method = {"resetToDefaultPose"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/github/L_Ender/lionfishapi/client/model/tools/AdvancedEntityModel;getAllParts()Ljava/lang/Iterable;"
      ),
      require = 0
   )
   private Iterable<AdvancedModelBox> sleepc$cachedParts(AdvancedEntityModel<?> model) {
      if (!CompatConfig.lionfishapiCacheModelParts) {
         return model.getAllParts();
      } else {
         Iterable<AdvancedModelBox> parts = this.sleepc$parts;
         if (parts != null) {
            return parts;
         } else {
            parts = model.getAllParts();
            if (!this.sleepc$foreign) {
               if (model.getClass().getName().startsWith("com.github.L_Ender.cataclysm.")) {
                  this.sleepc$parts = parts;
               } else {
                  this.sleepc$foreign = true;
               }
            }

            return parts;
         }
      }
   }
}
