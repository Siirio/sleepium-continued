package dev.lull.opt;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * One string's characters ask for the same font and the same buffer: asked once, not per character. After
 * ImmediatelyFast's fast_text_lookup (RaphiMC, LGPL-3.0-or-later).
 */
@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class IfTextLookupMixin {
    @Unique private ResourceLocation sleep$font;
    @Unique private FontSet sleep$fontSet;
    @Unique private RenderType sleep$type;
    @Unique private VertexConsumer sleep$buffer;

    @Redirect(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;getFontSet(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/gui/font/FontSet;"))
    private FontSet sleep$sameFont(Font font, ResourceLocation id) {
        if (sleep$font != id) {
            sleep$fontSet = ((IfTextFontAccessor) font).sleep$fontSet(id);
            sleep$font = id;
        }
        return sleep$fontSet;
    }

    @Redirect(method = "accept", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer sleep$sameBuffer(MultiBufferSource source, RenderType type) {
        // a buffer drawn in the middle of the string is asked for again
        if (sleep$type != type || sleep$buffer instanceof BufferBuilder builder && !builder.building()) {
            sleep$buffer = source.getBuffer(type);
            sleep$type = type;
        }
        return sleep$buffer;
    }
}
