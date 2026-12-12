package dev.lull.merged.compat.mixin.lionfishapi;

import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedEntityModel;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import dev.lull.merged.compat.CompatConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {AdvancedEntityModel.class},
   remap = false
)
public abstract class MixinLionfishDescendantCache {
   @Unique
   private final Map<String, Optional<AdvancedModelBox>> sleepc$descendants = new HashMap<>();

   @Inject(
      method = {"getAnyDescendantWithName"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$cachedDescendant(String key, CallbackInfoReturnable<Optional<AdvancedModelBox>> cir) {
      if (CompatConfig.lionfishapiCacheModelDescendants) {
         Optional<AdvancedModelBox> found = this.sleepc$descendants.get(key);
         if (found == null) {
            found = Optional.empty();

            for (AdvancedModelBox box : ((AdvancedEntityModel<?>)(Object)this).getAllParts()) {
               if (Objects.equals(box.boxName, key)) {
                  found = Optional.of(box);
                  break;
               }
            }

            this.sleepc$descendants.put(key, found);
         }

         cir.setReturnValue(found);
      }
   }
}
