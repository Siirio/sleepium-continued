package dev.lull.merged.compat.mixin.witherreincarnated;

import dev.lull.merged.compat.core.WrState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"com.alexander.witherreincarnated.events.ModifyAIEvent$5"},
   remap = false
)
public abstract class MixinWrAvoidWitherGate {
   @Inject(
      method = {"m_8036_", "canUse"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 1
   )
   private void sleepc$noWitherNoScan(CallbackInfoReturnable<Boolean> cir) {
      if (WrState.noServerWithers()) {
         cir.setReturnValue(false);
      }
   }
}
