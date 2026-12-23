package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.optsupport.ShaderPack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A particle wholly behind the camera is not turned into vertices: it cannot be on screen, so the picture is the same.
 * With a shader pack every particle is built as before (a shadow pass may see it).
 */
@Mixin(SingleQuadParticle.class)
public abstract class ParticleBehindCullMixin extends Particle {
    @Shadow public abstract float getQuadSize(float partialTick);

    private ParticleBehindCullMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @WrapMethod(method = "render")
    private void sleep$behind(VertexConsumer buffer, Camera camera, float partialTick, Operation<Void> original) {
        Vec3 eye = camera.getPosition();
        Vector3f look = camera.getLookVector();
        double depth = (Mth.lerp(partialTick, xo, x) - eye.x) * look.x()
                + (Mth.lerp(partialTick, yo, y) - eye.y) * look.y()
                + (Mth.lerp(partialTick, zo, z) - eye.z) * look.z();
        // a corner is at most size * sqrt(2) from the centre; the rest of the margin is for the camera's own offsets
        if (depth < -(2.0F * Math.abs(getQuadSize(partialTick)) + 0.5F) && !ShaderPack.shadowPass()) return;   // (with a shader pack too: the shadow map is drawn from the sun, where behind the camera is in view)
        original.call(buffer, camera, partialTick);
    }
}
