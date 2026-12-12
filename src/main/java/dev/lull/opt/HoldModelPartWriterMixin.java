package dev.lull.opt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.optsupport.PartBatch;
import dev.lull.optsupport.WriterRefusal;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Part drawing (PartBatch) replaces the call of {@code compile}, but the fast part writer of the renderer and of
 * Emberlens takes the whole of {@code render} first. For a part PartBatch can draw, that writer's buffer conversion is
 * refused once, so vanilla's body runs; every other part keeps the fast writer. The priority puts the first hook before
 * the writer's.
 */
@Mixin(value = ModelPart.class, priority = 900)
public abstract class HoldModelPartWriterMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void sleep$hold(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo ci) {
        if (PartBatch.accepts(buffer)) WriterRefusal.refuseNext();
    }

    /** vanilla's body is reached: a refusal no writer asked for does not stay */
    @Inject(method = RENDER, at = @At(value = "FIELD", target = "Lnet/minecraft/client/model/geom/ModelPart;visible:Z", ordinal = 0))
    private void sleep$release(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo ci) {
        WriterRefusal.drop();
    }
}
