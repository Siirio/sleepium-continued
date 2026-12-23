package dev.lull.opt;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.optsupport.MapAtlas;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link MapAtlas}: the map's pixels go into its atlas slot, and its quad reads them there. */
@Mixin(targets = "net.minecraft.client.gui.MapRenderer$MapInstance")
public abstract class IfMapInstanceMixin {
    @Shadow @Final @Mutable private RenderType renderType;
    @Shadow @Final private DynamicTexture texture;
    @Unique private MapAtlas.Slot sleep$slot;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sleep$takeSlot(net.minecraft.client.gui.MapRenderer renderer, int id, MapItemSavedData data, CallbackInfo ci) {
        sleep$slot = MapAtlas.next();
        renderType = RenderType.text(sleep$slot.name());
    }

    @Redirect(method = "updateTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void sleep$uploadToAtlas(DynamicTexture own) {
        sleep$slot.upload(texture.getPixels());
    }

    /** the four corners of the map's quad; the icons drawn after it keep their own coordinates */
    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;uv(FF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            slice = @Slice(to = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;endVertex()V", ordinal = 3)))
    private VertexConsumer sleep$atlasUv(VertexConsumer out, float u, float v) {
        return out.uv(sleep$slot.u(u), sleep$slot.v(v));
    }
}
