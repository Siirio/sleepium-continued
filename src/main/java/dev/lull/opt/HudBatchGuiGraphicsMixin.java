package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a screen element is batched, its quads go into the batch. After ImmediatelyFast (LGPL-3.0-or-later). */
@Mixin(value = GuiGraphics.class, priority = 1500)
public abstract class HudBatchGuiGraphicsMixin {
    @Shadow @Final private PoseStack pose;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final @Mutable private MultiBufferSource.BufferSource bufferSource;

    @Shadow
    protected abstract void fillGradient(VertexConsumer consumer, int x1, int y1, int x2, int y2, int z, int from, int to);

    @Inject(method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V", at = @At("HEAD"), cancellable = true)
    private void sleep$fill(RenderType type, int x1, int y1, int x2, int y2, int z, int color, CallbackInfo ci) {
        if (HudBatching.fill == null) return;
        ci.cancel();
        if (x1 < x2) { int t = x1; x1 = x2; x2 = t; }
        if (y1 < y2) { int t = y1; y1 = y2; y2 = t; }
        Matrix4f matrix = pose.last().pose();
        color = sleep$tinted(color);
        VertexConsumer out = HudBatching.fill.getBuffer(type);
        out.vertex(matrix, x1, y2, z).color(color).endVertex();
        out.vertex(matrix, x2, y2, z).color(color).endVertex();
        out.vertex(matrix, x2, y1, z).color(color).endVertex();
        out.vertex(matrix, x1, y1, z).color(color).endVertex();
    }

    @Inject(method = "fillGradient(Lnet/minecraft/client/renderer/RenderType;IIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void sleep$gradient(RenderType type, int x1, int y1, int x2, int y2, int from, int to, int z, CallbackInfo ci) {
        if (HudBatching.fill == null) return;
        ci.cancel();
        fillGradient(HudBatching.fill.getBuffer(type), x1, y1, x2, y2, z, sleep$tinted(from), sleep$tinted(to));
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("HEAD"), cancellable = true)
    private void sleep$blit(ResourceLocation texture, int x1, int x2, int y1, int y2, int z, float u1, float u2, float v1,
            float v2, CallbackInfo ci) {
        if (HudBatching.texture == null) return;
        ci.cancel();
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = sleep$layer(texture, false);
        out.vertex(matrix, x1, y1, z).uv(u1, v1).endVertex();
        out.vertex(matrix, x1, y2, z).uv(u1, v2).endVertex();
        out.vertex(matrix, x2, y2, z).uv(u2, v2).endVertex();
        out.vertex(matrix, x2, y1, z).uv(u2, v1).endVertex();
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void sleep$blitColored(ResourceLocation texture, int x1, int x2, int y1, int y2, int z, float u1, float u2, float v1,
            float v2, float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (HudBatching.texture == null) return;
        ci.cancel();
        RenderSystem.enableBlend();
        Matrix4f matrix = pose.last().pose();
        VertexConsumer out = sleep$layer(texture, true);
        out.vertex(matrix, x1, y1, z).color(red, green, blue, alpha).uv(u1, v1).endVertex();
        out.vertex(matrix, x1, y2, z).color(red, green, blue, alpha).uv(u1, v2).endVertex();
        out.vertex(matrix, x2, y2, z).color(red, green, blue, alpha).uv(u2, v2).endVertex();
        out.vertex(matrix, x2, y1, z).color(red, green, blue, alpha).uv(u2, v1).endVertex();
        RenderSystem.disableBlend();
    }

    @Unique
    private VertexConsumer sleep$layer(ResourceLocation texture, boolean colored) {
        return HudBatching.texture.getBuffer(HudBatching.textured(minecraft.getTextureManager().getTexture(texture).getId(), colored));
    }

    // an item model is written by the game itself, into whatever source the graphics holds
    @WrapMethod(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V")
    private void sleep$item(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, int offset,
            Operation<Void> original) {
        MultiBufferSource.BufferSource own = bufferSource;
        if (HudBatching.items instanceof MultiBufferSource.BufferSource batch) bufferSource = batch;
        try {
            original.call(entity, level, stack, x, y, seed, offset);
        } finally {
            bufferSource = own;
        }
    }

    @WrapMethod(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V")
    private void sleep$decorations(Font font, ItemStack stack, int x, int y, String count, Operation<Void> original) {
        HudBatching.beginOverlay();
        MultiBufferSource.BufferSource own = bufferSource;
        if (HudBatching.overlay instanceof MultiBufferSource.BufferSource batch) bufferSource = batch;
        try {
            original.call(font, stack, x, y, count);
        } finally {
            bufferSource = own;
            HudBatching.endOverlay();
        }
    }

    // while the field holds a batch, the game's own flush calls must not draw it
    @Inject(method = "flush", at = @At("HEAD"), cancellable = true)
    private void sleep$keepHeld(CallbackInfo ci) {
        if (HudBatching.active() && ((Object) bufferSource == HudBatching.items || (Object) bufferSource == HudBatching.overlay)) ci.cancel();
    }

    @Inject(method = "applyScissor", at = @At("HEAD"))
    private void sleep$flushBeforeClip(CallbackInfo ci) {
        HudBatching.flush();
    }

    @ModifyArg(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZ)I", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"))
    private MultiBufferSource sleep$sequenceText(MultiBufferSource source) {
        return HudBatching.text != null ? HudBatching.text : source;
    }

    @ModifyArg(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I"))
    private MultiBufferSource sleep$stringText(MultiBufferSource source) {
        return HudBatching.text != null ? HudBatching.text : source;
    }

    @Unique
    private static int sleep$argb(float a, float r, float g, float b) {
        return FastColor.ARGB32.color(Mth.clamp((int) (a * 255), 0, 255), Mth.clamp((int) (r * 255), 0, 255),
                Mth.clamp((int) (g * 255), 0, 255), Mth.clamp((int) (b * 255), 0, 255));
    }

    @Unique
    private static int sleep$tinted(int color) {
        float[] c = RenderSystem.getShaderColor();
        return FastColor.ARGB32.multiply(color, sleep$argb(c[3], c[0], c[1], c[2]));
    }
}
