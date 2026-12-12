package dev.lull.merged.compat.mixin.lionfishapi;

import com.github.L_Ender.lionfishapi.client.model.Transform;
import com.github.L_Ender.lionfishapi.client.model.Animations.ModelAnimator;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import dev.lull.merged.compat.CompatConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {ModelAnimator.class},
   remap = false
)
public abstract class MixinLionfishModelAnimator {
   @Shadow
   private HashMap<AdvancedModelBox, Transform> transformMap;
   @Shadow
   private HashMap<AdvancedModelBox, Transform> prevTransformMap;
   @Unique
   private final ArrayList<Transform> sleepc$pool = new ArrayList<>();

   @Redirect(
      method = {"getTransform"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/HashMap;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"
      ),
      require = 0
   )
   private Object sleepc$pooledTransform(HashMap<Object, Object> map, Object box, Function<Object, Object> factory) {
      if (!CompatConfig.lionfishapiLeanModelAnimator) {
         return map.computeIfAbsent(box, factory);
      } else {
         Object transform = map.get(box);
         if (transform == null) {
            ArrayList<Transform> pool = this.sleepc$pool;
            transform = pool.isEmpty() ? new Transform() : pool.remove(pool.size() - 1);
            map.put(box, transform);
         }

         return transform;
      }
   }

   @Redirect(
      method = {"update"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/HashMap;clear()V"
      ),
      require = 0
   )
   private void sleepc$recycleOnUpdate(HashMap<AdvancedModelBox, Transform> map) {
      this.sleepc$recycle(map);
   }

   @Redirect(
      method = {"endKeyframe(Z)V"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/HashMap;clear()V",
         ordinal = 0
      ),
      require = 0
   )
   private void sleepc$recycleOnKeyframe(HashMap<AdvancedModelBox, Transform> map) {
      this.sleepc$recycle(map);
   }

   @Redirect(
      method = {"endKeyframe(Z)V"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/HashMap;putAll(Ljava/util/Map;)V"
      ),
      require = 0
   )
   private void sleepc$swapMaps(HashMap<AdvancedModelBox, Transform> prev, Map<AdvancedModelBox, Transform> current) {
      if (CompatConfig.lionfishapiLeanModelAnimator && prev == this.prevTransformMap && current == this.transformMap && prev.isEmpty()) {
         this.prevTransformMap = this.transformMap;
         this.transformMap = prev;
      } else {
         prev.putAll(current);
      }
   }

   @Unique
   private void sleepc$recycle(HashMap<AdvancedModelBox, Transform> map) {
      if (CompatConfig.lionfishapiLeanModelAnimator && !map.isEmpty()) {
         for (Transform transform : map.values()) {
            transform.resetRotation();
            transform.resetOffset();
            this.sleepc$pool.add(transform);
         }
      }

      map.clear();
   }
}
