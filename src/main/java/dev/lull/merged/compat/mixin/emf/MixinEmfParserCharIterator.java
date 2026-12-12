package dev.lull.merged.compat.mixin.emf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.StringCharIterator;
import java.util.Iterator;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.animation.math.expression_tree.MathExpressionParser;

@Mixin(
   value = {MathExpressionParser.class},
   remap = false
)
public abstract class MixinEmfParserCharIterator {
   @WrapOperation(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/stream/Stream;iterator()Ljava/util/Iterator;"
      )},
      require = 0
   )
   private Iterator<?> sleepc$plainIterator(Stream<?> stream, Operation<Iterator<?>> original, @Local(argsOnly = true,ordinal = 0) String text) {
      return (Iterator<?>)(CompatConfig.emfCompiledPatterns ? new StringCharIterator(text) : (Iterator)original.call(new Object[]{stream}));
   }
}
