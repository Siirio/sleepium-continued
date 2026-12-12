package me.jellysquid.mods.sodium.mixin.extras.fontshadow;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.gui.Font.StringRenderOutput;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.embeddedt.embeddium.extras.EmbyConfig;

@Mixin({Font.class})
public class FontMixin {
   @Inject(
      method = {"Lnet/minecraft/client/gui/Font;renderText(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void inject$renderText(
      String pText,
      float pX,
      float pY,
      int pColor,
      boolean pDropShadow,
      Matrix4f pMatrix,
      MultiBufferSource pBuffer,
      DisplayMode pDisplayMode,
      int pBackgroundColor,
      int pPackedLightCoords,
      CallbackInfoReturnable<Float> cir
   ) {
      if (!EmbyConfig.fontShadowsCache && pDropShadow) {
         cir.setReturnValue(0.0F);
      }
   }

   @Inject(
      method = {"Lnet/minecraft/client/gui/Font;renderText(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)F"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void inject$renderText(
      FormattedCharSequence pText,
      float pX,
      float pY,
      int pColor,
      boolean pDropShadow,
      Matrix4f pMatrix,
      MultiBufferSource pBuffer,
      DisplayMode pDisplayMode,
      int pBackgroundColor,
      int pPackedLightCoords,
      CallbackInfoReturnable<Float> cir
   ) {
      if (!EmbyConfig.fontShadowsCache && pDropShadow) {
         cir.setReturnValue(0.0F);
      }
   }

   @Mixin({StringRenderOutput.class})
   public static class StringRenderOutputMixin {
      @Shadow
      @Final
      private boolean dropShadow;

      @Inject(
         method = {"accept"},
         at = {@At("HEAD")},
         cancellable = true
      )
      public void inject$accept(int pPositionInCurrentSequence, Style pStyle, int pCodePoint, CallbackInfoReturnable<Boolean> cir) {
         if (!EmbyConfig.fontShadowsCache && this.dropShadow) {
            cir.setReturnValue(false);
         }
      }
   }
}
