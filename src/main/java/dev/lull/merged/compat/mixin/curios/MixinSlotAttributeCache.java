package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.SlotAttribute;

@Mixin(
   value = {SlotAttribute.class},
   remap = false
)
public abstract class MixinSlotAttributeCache {
   @Mutable
   @Shadow
   @Final
   private static Map<String, SlotAttribute> SLOT_ATTRIBUTES;

   @Inject(
      method = {"<clinit>"},
      at = {@At("TAIL")},
      require = 0
   )
   private static void sleepc$useConcurrentSlotAttributeCache(CallbackInfo ci) {
      if (CompatConfig.curiosThreadSafeCaches) {
         Map<String, SlotAttribute> current = SLOT_ATTRIBUTES;
         SLOT_ATTRIBUTES = current == null ? new ConcurrentHashMap<>() : new ConcurrentHashMap<>(current);
      }
   }
}
