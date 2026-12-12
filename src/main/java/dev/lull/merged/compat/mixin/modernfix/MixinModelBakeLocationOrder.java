package dev.lull.merged.compat.mixin.modernfix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.InsertionOrderedLinkedSet;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import org.embeddedt.modernfix.forge.dynresources.ModelBakeEventHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {ModelBakeEventHelper.class},
   remap = false
)
public abstract class MixinModelBakeLocationOrder {
   @WrapOperation(
      method = {"<init>"},
      at = {@At(
         value = "NEW",
         target = "(I)Lit/unimi/dsi/fastutil/objects/ObjectLinkedOpenHashSet;"
      )},
      require = 0
   )
   private ObjectLinkedOpenHashSet<Object> sleepc$walkLocationsInOrder(int expected, Operation<ObjectLinkedOpenHashSet<Object>> original) {
      return (ObjectLinkedOpenHashSet<Object>)(!CompatConfig.modernfixOrderedModelLocations
         ? (ObjectLinkedOpenHashSet)original.call(new Object[]{expected})
         : new InsertionOrderedLinkedSet<>(expected));
   }
}
