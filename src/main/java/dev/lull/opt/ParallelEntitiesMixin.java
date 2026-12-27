package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lull.optsupport.ParallelRender;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * exp/parallel-render (client): the entity loop of renderLevel queues its entities (ParallelRender starts the eligible
 * ones on workers at once) and the queue is drained in order right after the loop, before the batch is ended; a
 * worker job is merged through renderEntity (its dispatcher call: ParallelRender.merge).
 */
@Mixin(LevelRenderer.class)
public abstract class ParallelEntitiesMixin {
    @Redirect(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderEntity(Lnet/minecraft/world/entity/Entity;DDDFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"))
    private void sleep$queue(LevelRenderer self, Entity e, double camX, double camY, double camZ, float pt, PoseStack pose, MultiBufferSource buffers) {
        boolean prof = dev.lull.optsupport.FrameProfile.ON && dev.lull.optsupport.FrameThread.drawingHere();
        if (prof) dev.lull.optsupport.FrameProfile.INSTANCE.push("queue");
        ParallelRender.enqueue(self, e, camX, camY, camZ, pt, pose, buffers);
        if (prof) dev.lull.optsupport.FrameProfile.INSTANCE.pop();
    }

    /**
     * The merge of a worker job goes through vanilla's renderEntity: its dispatcher call takes the job's bytes. A wrap,
     * not a redirect, so that a mod that changes the call's arguments (Whitecap lifts an entity on a wave) composes with
     * it: such a call no longer matches the job, merge answers false and the render thread draws that entity.
     */
    @WrapOperation(method = "renderEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render(Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void sleep$merge(EntityRenderDispatcher d, Entity e, double x, double y, double z, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light,
                             Operation<Void> original) {
        if (!ParallelRender.merge(e, x, y, z, yaw, pt, pose, buffers, light)) original.call(d, e, x, y, z, yaw, pt, pose, buffers, light);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endLastBatch()V", ordinal = 0))
    private void sleep$drain(CallbackInfo ci) {
        // -Dsleep.drawStats: the entity loop ("entities"), the drain of its queue, and what follows until block entities
        if (dev.lull.Probes.DRAW_ON) dev.lull.Probes.section("entities/drain");
        boolean prof = dev.lull.optsupport.FrameProfile.ON && dev.lull.optsupport.FrameThread.drawingHere();
        if (prof) dev.lull.optsupport.FrameProfile.INSTANCE.push("drain");
        ParallelRender.drain((LevelRenderer) (Object) this);
        if (prof) dev.lull.optsupport.FrameProfile.INSTANCE.pop();
        if (dev.lull.Probes.DRAW_ON) dev.lull.Probes.section("entities/after");
    }
}
