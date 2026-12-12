package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lull.optsupport.ShaderPack;
import net.minecraft.client.gui.MapRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ShadowSkipSignMixin's maps in item frames: the frame casts the shadow, the picture on it is not drawn into it. */
@Mixin(ItemFrameRenderer.class)
public abstract class ShadowSkipMapMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/MapRenderer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/level/saveddata/maps/MapItemSavedData;ZI)V"))
    private void sleep$noShadowMap(MapRenderer renderer, PoseStack pose, MultiBufferSource buffers, int id, MapItemSavedData data,
                                   boolean decorations, int light, Operation<Void> original) {
        if (!ShaderPack.shadowPass()) original.call(renderer, pose, buffers, id, data, decorations, light);
    }
}
