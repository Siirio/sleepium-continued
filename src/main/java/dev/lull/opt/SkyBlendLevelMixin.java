package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.optsupport.SkyBlend;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.CubicSampler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The sky colour's biome blend (SkyBlend). */
@Mixin(ClientLevel.class)
public abstract class SkyBlendLevelMixin {
    @Unique private final SkyBlend sleep$skyBlend = new SkyBlend();

    @WrapOperation(method = "getSkyColor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/CubicSampler;gaussianSampleVec3(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/util/CubicSampler$Vec3Fetcher;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 sleep$blendOnce(Vec3 at, CubicSampler.Vec3Fetcher fetcher, Operation<Vec3> original) {
        return sleep$skyBlend.sample((ClientLevel) (Object) this, at, fetcher, original);
    }
}
