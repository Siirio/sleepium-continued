package dev.lull.merged.compat.mixin.punchy;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PunchyMemos;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchy.client.render.ToolTuning;
import punchy.config.PunchyTuningConfig.CustomAnimationEntry;

@Mixin(
   value = {ToolTuning.class},
   remap = false
)
public abstract class MixinPunchyAnimationMerge {
   @WrapMethod(
      method = {"mergeAnimationEntries"},
      require = 0
   )
   private static List<CustomAnimationEntry> sleepc$memoMerge(
      List<CustomAnimationEntry> primary, List<CustomAnimationEntry> defaults, Operation<List<CustomAnimationEntry>> original
   ) {
      if (!CompatConfig.punchyMemoAnimationMerge) {
         return (List<CustomAnimationEntry>)original.call(new Object[]{primary, defaults});
      } else {
         Object known = PunchyMemos.merged(primary, defaults);
         if (known != null) {
            return (List<CustomAnimationEntry>)PunchyMemos.unwrapMerged(known);
         } else {
            List<CustomAnimationEntry> merged = (List<CustomAnimationEntry>)original.call(new Object[]{primary, defaults});
            PunchyMemos.rememberMerged(primary, defaults, merged);
            return merged;
         }
      }
   }

   @Inject(
      method = {"clearCustomItemAnimationCache"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void sleepc$forgetMerged(CallbackInfo ci) {
      PunchyMemos.forgetMerged();
   }
}
