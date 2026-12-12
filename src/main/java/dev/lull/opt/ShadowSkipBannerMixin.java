package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.optsupport.ShaderPack;
import java.util.List;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** ShadowSkipSignMixin's banners and shields: the flag itself casts its shadow, its patterns are not drawn again. */
@Mixin(BannerRenderer.class)
public abstract class ShadowSkipBannerMixin {
    @WrapOperation(method = "renderPatterns(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/resources/model/Material;ZLjava/util/List;Z)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;size()I", remap = false))
    private static int sleep$noShadowPatterns(List<?> patterns, Operation<Integer> original) {
        return ShaderPack.shadowPass() ? 0 : original.call(patterns);
    }
}
