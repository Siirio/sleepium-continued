package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.merged.particlecore.ParticleLimits;
import dev.lull.optsupport.ShaderPack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Particles farther away than the render distance are not built. Other limits of how many particles there are can be
 * set in config/sleepium.properties; without that they are vanilla's.
 */
@Mixin(SingleQuadParticle.class)
public abstract class ParticleCoreRenderMixin extends Particle {
    private ParticleCoreRenderMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @WrapMethod(method = "render")
    private void sleep$far(VertexConsumer buffer, Camera camera, float partialTick, Operation<Void> original) {
        if (!ShaderPack.shadowPass() && ParticleLimits.farAway(x, y, z, camera)) return;
        original.call(buffer, camera, partialTick);
    }
}
