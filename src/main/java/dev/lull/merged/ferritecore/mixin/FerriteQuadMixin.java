package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.ModelCaches;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** equal quads of the models being loaded share one vertex array (FerriteCore's bakedQuadDeduplication, MIT) */
@Mixin(SimpleBakedModel.Builder.class)
public abstract class FerriteQuadMixin {
    @Inject(method = "addUnculledFace", at = @At("HEAD"))
    private void sleep$shareUnculled(BakedQuad quad, CallbackInfoReturnable<SimpleBakedModel.Builder> cir) {
        quad.vertices = ModelCaches.vertices(quad.vertices);
    }

    @Inject(method = "addCulledFace", at = @At("HEAD"))
    private void sleep$shareCulled(Direction side, BakedQuad quad, CallbackInfoReturnable<SimpleBakedModel.Builder> cir) {
        quad.vertices = ModelCaches.vertices(quad.vertices);
    }
}
