package dev.lull.merged.compat.mixin.emf;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.NumberSyntax;
import dev.lull.merged.compat.core.RegexCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import traben.entity_model_features.models.animation.math.expression_tree.MathExpressionParser;

@Mixin(
   value = {MathExpressionParser.class},
   remap = false
)
public abstract class MixinMathExpressionParserTokens {
   @Redirect(
      method = {"readVariableOrConstant"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/Float;parseFloat(Ljava/lang/String;)F"
      ),
      require = 0
   )
   private float sleepc$parseWithoutThrowing(String token) {
      return CompatConfig.emfParseTokensWithoutExceptions ? NumberSyntax.parseFloat(token) : Float.parseFloat(token);
   }

   @Redirect(
      method = {"readVariableOrConstant"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/String;matches(Ljava/lang/String;)Z"
      ),
      require = 0
   )
   private boolean sleepc$compiledOnce(String input, String regex) {
      return CompatConfig.emfCompiledPatterns ? RegexCache.matches(input, regex) : input.matches(regex);
   }
}
