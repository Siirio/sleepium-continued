package dev.lull.merged.compat.mixin.alltheleaks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"dev.uncandango.alltheleaks.events.common.GameBusEvent"},
   remap = false
)
public abstract class MixinAtlServerStopGc {
   @WrapOperation(
      method = {"onClosedServer"},
      at = {@At(
         value = "INVOKE",
         target = "Ldev/uncandango/alltheleaks/feature/common/mods/minecraft/MemoryMonitor;runExplicitGc()Z"
      )},
      require = 0
   )
   private static boolean sleepc$skipServerStopGc(Operation<Boolean> original) {
      return CompatConfig.alltheleaksSkipServerStopGc ? false : (Boolean)original.call(new Object[0]);
   }
}
