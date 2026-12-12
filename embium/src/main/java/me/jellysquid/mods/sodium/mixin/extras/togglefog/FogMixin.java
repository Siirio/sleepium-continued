package me.jellysquid.mods.sodium.mixin.extras.togglefog;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.FogRenderer.FogData;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import org.embeddedt.embeddium.extras.EmbyConfig;

@Mixin(
   value = {FogRenderer.class},
   priority = 910
)
public abstract class FogMixin {
   @Unique
   private static final float FOG_START = -8.0F;
   @Unique
   private static final float FOG_END = 1000000.0F;

   @Inject(
      method = {"Lnet/minecraft/client/renderer/FogRenderer;setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderFogStart(F)V",
         shift = Shift.BEFORE
      )},
      locals = LocalCapture.CAPTURE_FAILHARD
   )
   private static void inject$fogDistance(
      Camera camera,
      FogMode fogMode,
      float farPlaneDistance,
      boolean shouldCreateFog,
      float partialTick,
      CallbackInfo ci,
      FogType fogType,
      Entity entity,
      FogData fogData
   ) {
      if (!EmbyConfig.fogCache) {
         fogData.start = -8.0F;
         fogData.end = 1000000.0F;
         fogData.shape = FogShape.SPHERE;
      }
   }
}
