package dev.lull.merged.compat.mixin.geckolib;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.NumberSyntax;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import software.bernie.geckolib.core.molang.MolangParser;

@Mixin(
   value = {MolangParser.class},
   remap = false
)
public abstract class MixinMolangParserNumbers {
   @Redirect(
      method = {"parseJson"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/Double;parseDouble(Ljava/lang/String;)D"
      ),
      require = 0
   )
   private static double sleepc$parseWithoutThrowing(String text) {
      return CompatConfig.geckolibParseMolangNumbersWithoutExceptions ? NumberSyntax.parseDouble(text) : Double.parseDouble(text);
   }
}
