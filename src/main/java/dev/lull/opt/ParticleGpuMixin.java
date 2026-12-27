package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.Map;
import java.util.Queue;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lull.optsupport.ParallelParticleRender;
import dev.lull.optsupport.ParticleGpu;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * exp/particle-gpu (client): ParticleEngine.render's lists of plain particles drawn from records (ParticleGpu).
 * 1.20.1: the Forge overload with the frustum (remap = false; the calls inside it are vanilla's, remapped); the sheet
 * begins into the Tesselator's builder and its end draws.
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleGpuMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V";

    // Forge retains an empty queue after the last particle dies. Leave custom render types
    // alone because their begin/end hooks may do work even without queued particles.
    @WrapOperation(method = RENDER, remap = false, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object sleep$skipEmptySheet(Map<?, ?> map, Object type, Operation<Object> get) {
        Object value = get.call(map, type);
        if (value instanceof Queue<?> queue && queue.isEmpty() &&
                (type == ParticleRenderType.PARTICLE_SHEET_OPAQUE || type == ParticleRenderType.PARTICLE_SHEET_LIT ||
                 type == ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT || type == ParticleRenderType.TERRAIN_SHEET)) {
            return null;
        }
        return value;
    }

    @Unique
    private Camera sleep$camera;
    @Unique
    private float sleep$partial;

    @Inject(method = RENDER, at = @At("HEAD"), remap = false)
    private void sleep$lightOpen(PoseStack pose, MultiBufferSource.BufferSource buffers, LightTexture light, Camera camera, float partialTicks,
                                 Frustum frustum, CallbackInfo ci) {
        this.sleep$camera = camera;
        this.sleep$partial = partialTicks;
        dev.lull.optsupport.ParticleLightMemo.window(true);
    }

    @Inject(method = RENDER, at = @At("RETURN"), remap = false)
    private void sleep$lightClose(CallbackInfo ci) {
        dev.lull.optsupport.ParticleLightMemo.window(false);
    }

    @Redirect(method = RENDER, remap = false, at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/client/particle/ParticleRenderType;begin(Lcom/mojang/blaze3d/vertex/BufferBuilder;Lnet/minecraft/client/renderer/texture/TextureManager;)V"))
    private void sleep$begin(ParticleRenderType type, BufferBuilder bb, TextureManager textures) {
        type.begin(bb, textures);
        java.util.Map<ParticleRenderType, java.util.Queue<Particle>> held = dev.lull.optsupport.FrameThread.heldParticles();   // (a frame drawn while the main thread ticks: the queues held for it)
        java.util.Queue<Particle> queue = (held != null ? held : ((ParticleEngineAccessor) this).sleep$particles()).get(type);
        ParticleGpu.begin(type, ((BufferBuilderAccessor) bb).sleep$building() ? bb : null, queue);
        if (!ParticleGpu.listOn()) ParallelParticleRender.prepare(queue, bb, this.sleep$camera, this.sleep$partial);
    }

    @Redirect(method = RENDER, remap = false, at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V"))
    private void sleep$render(Particle particle, VertexConsumer buffer, Camera camera, float partialTicks) {
        if (!ParticleGpu.add(particle, camera, partialTicks) && !ParallelParticleRender.splice(particle, buffer)) particle.render(buffer, camera, partialTicks);
    }

    @Redirect(method = RENDER, remap = false, at = @At(value = "INVOKE", remap = true, target = "Lnet/minecraft/client/particle/ParticleRenderType;end(Lcom/mojang/blaze3d/vertex/Tesselator;)V"))
    private void sleep$end(ParticleRenderType type, Tesselator tesselator) {
        ParticleGpu.beforeBuild(tesselator.getBuilder());
        type.end(tesselator);
        ParticleGpu.afterEnd();
        ParallelParticleRender.done();
    }
}
