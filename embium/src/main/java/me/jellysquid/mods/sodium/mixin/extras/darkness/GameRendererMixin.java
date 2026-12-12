package me.jellysquid.mods.sodium.mixin.extras.darkness;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.embeddedt.embeddium.extras.foundation.darkness.DarknessPlus;
import me.jellysquid.mods.sodium.mixin.extras.darkness.accessors.LightTextureAccessor;

@Mixin({GameRenderer.class})
public abstract class GameRendererMixin {
   @Shadow
   @Final
   private LightTexture lightTexture;

   @Shadow
   public abstract Minecraft getMinecraft();

   @Inject(
      method = {"Lnet/minecraft/client/renderer/GameRenderer;renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V"},
      at = {@At("HEAD")}
   )
   private void inject$renderLevel(float tickDelta, long nanos, PoseStack matrixStack, CallbackInfo ci) {
      Minecraft mc = this.getMinecraft();
      LightTextureAccessor lightTexAccessor = (LightTextureAccessor)this.lightTexture;
      if (lightTexAccessor.isDirty()) {
         mc.getProfiler().push("lightTex");
         DarknessPlus.updateLuminance(tickDelta, mc, (GameRenderer)(Object)this, lightTexAccessor.getFlicker());
         mc.getProfiler().pop();
      }
   }
}
