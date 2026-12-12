package dev.lull.merged.compat.mixin.legendarymonsters;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"net.miauczel.legendary_monsters.client.event.ClientEvent"},
   remap = false
)
public abstract class MixinLegendaryMonstersCameraEvents {
   @Inject(
      method = {"setDynamicZoom"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipDeadZoomWork(ComputeCameraAngles event, CallbackInfo ci) {
      if (CompatConfig.legendarymonstersSkipDeadZoomWork) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"onCameraSetup"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$guardCameraNullPlayer(ComputeCameraAngles event, CallbackInfo ci) {
      if (CompatConfig.legendarymonstersGuardCameraNullPlayer && Minecraft.getInstance().player == null) {
         ci.cancel();
      }
   }
}
