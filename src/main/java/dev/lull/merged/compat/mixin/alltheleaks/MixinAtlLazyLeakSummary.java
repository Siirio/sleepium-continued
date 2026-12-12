package dev.lull.merged.compat.mixin.alltheleaks;

import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.CompatConfig;
import dev.uncandango.alltheleaks.config.ATLProperties;
import dev.uncandango.alltheleaks.feature.common.mods.minecraft.MemoryMonitor;
import dev.uncandango.alltheleaks.report.ReportManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(
   value = {ReportManager.class},
   remap = false
)
public abstract class MixinAtlLazyLeakSummary {
   @ModifyVariable(
      method = {"registerTask"},
      at = @At("HEAD"),
      argsOnly = true
   )
   private static Runnable sleepc$lazyLeakSummary(Runnable task, @Local(argsOnly = true) String name) {
      if (!CompatConfig.alltheleaksLazyLeakSummary) {
         return task;
      } else if ("update_leak_summary".equals(name)) {
         return () -> {
            if (ATLProperties.get().showSummaryOnDebugScreen) {
               task.run();
            }
         };
      } else {
         return "passive_memory_leak_report".equals(name) ? () -> {
            MemoryMonitor.updateLeakSummary();
            task.run();
         } : task;
      }
   }
}
