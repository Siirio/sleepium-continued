package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import java.lang.reflect.Field;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.core.XaeroWorldMapCore;

@Mixin(
   value = {XaeroWorldMapCore.class},
   remap = false
)
public abstract class MixinXaeroWorldMapCoreChunkCleanField {
   @Unique
   private static Field sleepc$openedField;

   @Inject(
      method = {"ensureField"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$skipAccessChecks(CallbackInfo ci) {
      Field field = XaeroWorldMapCore.chunkCleanField;
      if (field != null && field != sleepc$openedField && CompatConfig.xaeroworldmapOpenReflectedFields) {
         field.setAccessible(true);
         sleepc$openedField = field;
      }
   }
}
