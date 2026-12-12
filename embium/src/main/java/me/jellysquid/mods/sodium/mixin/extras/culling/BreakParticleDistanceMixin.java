package me.jellysquid.mods.sodium.mixin.extras.culling;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.loading.LoadingModList;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No break particles for a block more than 8 blocks away or well outside the view. Not with Valkyrien Skies, whose
 * block positions on ships are not world positions. (The rule of Flerovium by MoePus, LGPL-3.0.)
 */
@Mixin(ParticleEngine.class)
public class BreakParticleDistanceMixin {
    @Inject(method = "destroy", at = @At("HEAD"), cancellable = true)
    private void embeddium$skipUnseen(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!EmbyConfig.farBreakParticleCullingCache || LoadingModList.get().getModFileById("valkyrienskies") != null) {
            return;
        }

        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 offset = pos.getCenter().subtract(camera.getPosition());
        double distance = offset.length();

        if (distance > 8.0) {
            ci.cancel();
            return;
        }

        Vector3f look = camera.getLookVector();
        float facing = (float) ((offset.x * look.x + offset.y * look.y + offset.z * look.z) / distance);

        // the nearer the block, the wider the cone that still counts as seen
        if (facing < Mth.lerp(Mth.clamp((float) distance - 2.0F, 0.0F, 6.0F) / 6.0F, 0.5F, 0.98F)) {
            ci.cancel();
        }
    }
}
