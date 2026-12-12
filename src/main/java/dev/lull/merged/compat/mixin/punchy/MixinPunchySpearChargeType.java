package dev.lull.merged.compat.mixin.punchy;

import dev.lull.merged.compat.CompatConfig;
import java.util.IdentityHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import punchy.config.PunchyTuningConfig.CustomAnimationEntry;

@Mixin(
   targets = {"punchy.client.state.SpearStateMachine"},
   remap = false
)
public abstract class MixinPunchySpearChargeType {
   @Unique
   private static final IdentityHashMap<String, Boolean> sleepc$known = new IdentityHashMap<>();

   @Inject(
      method = {"isSpearChargeType"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$knownType(CustomAnimationEntry entry, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.punchyCacheBlacklistMatch && entry != null && entry.type != null) {
         Boolean known = sleepc$known.get(entry.type);
         if (known != null) {
            cir.setReturnValue(known);
         }
      }
   }

   @Inject(
      method = {"isSpearChargeType"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$rememberType(CustomAnimationEntry entry, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.punchyCacheBlacklistMatch && entry != null && entry.type != null && sleepc$known.size() < 256) {
         sleepc$known.put(entry.type, (Boolean)cir.getReturnValue());
      }
   }
}
