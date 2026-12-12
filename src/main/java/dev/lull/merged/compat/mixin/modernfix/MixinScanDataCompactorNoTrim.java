package dev.lull.merged.compat.mixin.modernfix;

import java.util.ArrayList;
import org.embeddedt.modernfix.forge.load.ModFileScanDataCompactor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {ModFileScanDataCompactor.class},
   remap = false
)
public abstract class MixinScanDataCompactorNoTrim {
   @Redirect(
      method = {"lambda$compact$1"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/ArrayList;trimToSize()V"
      ),
      require = 0
   )
   private static void sleepc$leaveSharedListAlone(ArrayList<?> list) {
   }
}
