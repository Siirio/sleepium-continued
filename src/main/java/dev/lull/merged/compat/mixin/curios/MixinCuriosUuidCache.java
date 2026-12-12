package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.mixin.CuriosImplMixinHooks;

@Mixin(
   value = {CuriosImplMixinHooks.class},
   remap = false
)
public abstract class MixinCuriosUuidCache {
   @Mutable
   @Shadow
   @Final
   private static Map<String, UUID> UUIDS;

   @Inject(
      method = {"<clinit>"},
      at = {@At("TAIL")},
      require = 0
   )
   private static void sleepc$useConcurrentUuidCache(CallbackInfo ci) {
      if (CompatConfig.curiosThreadSafeCaches) {
         Map<String, UUID> current = UUIDS;
         UUIDS = current == null ? new ConcurrentHashMap<>() : new ConcurrentHashMap<>(current);
      }
   }
}
