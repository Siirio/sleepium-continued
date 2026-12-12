package me.jellysquid.mods.sodium.mixin.extras.fps;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.util.profiling.metrics.profiling.MetricsRecorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.foundation.fps.accessors.IUsageGPU;

@Mixin({Minecraft.class})
public abstract class GpuUsageMixin implements IUsageGPU {
   @Shadow
   public MultiPlayerGameMode gameMode;
   @Shadow
   private double gpuUtilization;
   @Unique
   private double embPlus$gpuUsage = 0.0;

   @WrapOperation(
      method = {"Lnet/minecraft/client/Minecraft;runTick(Z)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/profiling/metrics/profiling/MetricsRecorder;isRecording()Z"
      )}
   )
   private boolean redirect$isRecording(MetricsRecorder instance, Operation<Boolean> original) {
      return this.gameMode == null
         ? (Boolean)original.call(new Object[]{instance})
         : ((EmbyConfig.FPSDisplaySystemMode)EmbyConfig.fpsDisplaySystemMode.get()).gpu() || (Boolean)original.call(new Object[]{instance});
   }

   @Inject(
      method = {"Lnet/minecraft/client/Minecraft;runTick(Z)V"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/Minecraft;fpsString:Ljava/lang/String;"
      )}
   )
   private void inject$fpsStringAssign(boolean pRenderLevel, CallbackInfo ci) {
      this.embPlus$gpuUsage = this.gpuUtilization;
   }

   @Override
   public double embPlus$getSyncGpu() {
      return this.embPlus$gpuUsage;
   }
}
