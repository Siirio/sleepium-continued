package dev.lull.opt;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.particlecore.ParticleLimits;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

/** ParticleCoreRenderMixin's chances per particle type and for the game's particle setting; none set, nothing changes. */
@Mixin(LevelRenderer.class)
public abstract class ParticleCoreSpawnMixin {
    @Inject(method = "addParticleInternal(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void sleep$type(ParticleOptions options, boolean force, boolean decreased, double x, double y, double z,
                            double xSpeed, double ySpeed, double zSpeed, CallbackInfoReturnable<Particle> cir) {
        if (ParticleLimits.dropped(options)) cir.setReturnValue(null);
    }

    @ModifyReturnValue(method = "calculateParticleLevel", at = @At("RETURN"))
    private ParticleStatus sleep$level(ParticleStatus status) {
        if (status == ParticleStatus.ALL && ThreadLocalRandom.current().nextDouble() < ParticleLimits.REDUCE_ALL) {
            status = ParticleStatus.DECREASED;
        }
        if (status == ParticleStatus.DECREASED && ThreadLocalRandom.current().nextDouble() < ParticleLimits.REDUCE_DECREASED) {
            status = ParticleStatus.MINIMAL;
        }
        return status;
    }
}
