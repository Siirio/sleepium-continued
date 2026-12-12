package dev.lull.merged.compat.mixin.neobackports;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"net.nikdo53.neobackports.io.components.DataDefault"},
   remap = false
)
public abstract class MixinNeoBackportsDataDefaults {
   @Unique
   private static volatile Map sleepc$defaultsSource;
   @Unique
   private static volatile ImmutableMap sleepc$defaultsView;

   @WrapOperation(
      method = {"getDefaults"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/google/common/collect/ImmutableMap;copyOf(Ljava/util/Map;)Lcom/google/common/collect/ImmutableMap;"
      )},
      require = 0
   )
   private static ImmutableMap sleepc$reuseDefaultsView(Map source, Operation<ImmutableMap> original) {
      if (CompatConfig.neobackportsCacheComponentDefaults && source != null) {
         ImmutableMap view = sleepc$defaultsView;
         if (view != null && sleepc$defaultsSource == source && view.size() == source.size()) {
            return view;
         } else {
            ImmutableMap built = (ImmutableMap)original.call(new Object[]{source});
            sleepc$defaultsView = built;
            sleepc$defaultsSource = source;
            return built;
         }
      } else {
         return (ImmutableMap)original.call(new Object[]{source});
      }
   }
}
