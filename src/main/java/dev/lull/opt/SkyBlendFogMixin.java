package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.optsupport.SkyBlend;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The fog colour's biome blend (SkyBlend). */
@Mixin(FogRenderer.class)
public abstract class SkyBlendFogMixin {
    @Unique private static final SkyBlend sleep$fogBlend = new SkyBlend();

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 sleep$blendOnce(Vec3 at, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original,
            @Local(argsOnly = true) ClientLevel level) {
        return sleep$fogBlend.sample(level, at, fetcher, original);
    }
}
