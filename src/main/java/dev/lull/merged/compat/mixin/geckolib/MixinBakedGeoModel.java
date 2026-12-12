package dev.lull.merged.compat.mixin.geckolib;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

@Mixin(
   value = {BakedGeoModel.class},
   remap = false
)
public abstract class MixinBakedGeoModel {
   @Unique
   private volatile Map<String, Optional<GeoBone>> sleepc$boneLookup;

   @WrapMethod(
      method = {"getBone"},
      require = 0
   )
   private Optional<GeoBone> sleepc$cacheBoneLookup(String name, Operation<Optional<GeoBone>> original) {
      if (!CompatConfig.geckolibCacheBoneLookup) {
         return (Optional<GeoBone>)original.call(new Object[]{name});
      } else {
         Map<String, Optional<GeoBone>> cache = this.sleepc$boneLookup;
         if (cache != null) {
            Optional<GeoBone> hit = cache.get(name);
            if (hit != null) {
               return hit;
            }
         }

         Optional<GeoBone> result = (Optional<GeoBone>)original.call(new Object[]{name});
         if (cache == null) {
            cache = new ConcurrentHashMap<>();
            this.sleepc$boneLookup = cache;
         }

         if (result != null) {
            cache.put(name, result);
         }

         return result;
      }
   }
}
