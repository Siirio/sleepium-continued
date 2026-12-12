package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import java.util.Collections;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability.CurioInventoryWrapper;

@Mixin(
   value = {CurioInventoryWrapper.class},
   remap = false
)
public abstract class MixinCurioInventoryMapView {
   @Unique
   private Map<String, ICurioStacksHandler> sleepc$viewBacking;
   @Unique
   private Map<String, ICurioStacksHandler> sleepc$view;

   @Redirect(
      method = {"getCurios"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/Collections;unmodifiableMap(Ljava/util/Map;)Ljava/util/Map;"
      ),
      require = 0
   )
   private Map<String, ICurioStacksHandler> sleepc$reuseCurioMapView(Map<String, ICurioStacksHandler> backing) {
      if (CompatConfig.curiosReuseCurioMapView && backing != null) {
         if (this.sleepc$viewBacking != backing) {
            this.sleepc$viewBacking = backing;
            this.sleepc$view = Collections.unmodifiableMap(backing);
         }

         return this.sleepc$view;
      } else {
         return Collections.unmodifiableMap(backing);
      }
   }
}
