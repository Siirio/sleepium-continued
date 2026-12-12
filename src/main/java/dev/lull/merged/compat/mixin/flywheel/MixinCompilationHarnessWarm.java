package dev.lull.merged.compat.mixin.flywheel;

import dev.lull.merged.compat.core.FlywheelWarm;
import dev.engine_room.flywheel.backend.compile.core.CompilationHarness;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {CompilationHarness.class},
   remap = false
)
public abstract class MixinCompilationHarnessWarm {
   @Inject(
      method = {"compile"},
      at = {@At("RETURN")}
   )
   private void sleepc$record(Object key, CallbackInfoReturnable<?> cir) {
      FlywheelWarm.compiled(this, key);
   }
}
