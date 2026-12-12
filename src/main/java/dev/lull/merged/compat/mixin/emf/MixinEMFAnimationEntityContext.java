package dev.lull.merged.compat.mixin.emf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.animation.math.EMFMath;

@Mixin(
   value = {EMFMath.class},
   remap = false
)
public abstract class MixinEMFAnimationEntityContext {
   @WrapOperation(
      method = {"getAngerTime"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
         ordinal = 0
      )},
      require = 0
   )
   private static Object sleepc$dropZeroAngerEntry(Map<Object, Object> map, Object key, Object value, Operation<Object> original) {
      return !CompatConfig.emfDropZeroAngerEntries ? original.call(new Object[]{map, key, value}) : map.remove(key);
   }
}
