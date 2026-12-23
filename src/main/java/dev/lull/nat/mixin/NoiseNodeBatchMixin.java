package dev.lull.nat.mixin;

import dev.lull.nat.NoiseBatch;
import dev.lull.nat.ProgrammedNoise;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Noise")
public abstract class NoiseNodeBatchMixin {
    @Shadow @Final private DensityFunction.NoiseHolder noise;
    @Shadow @Final private double xzScale;
    @Shadow @Final private double yScale;

    @Inject(method = "fillArray", at = @At("HEAD"), cancellable = true)
    private void sleep$batch(double[] array, DensityFunction.ContextProvider provider, CallbackInfo ci) {
        NormalNoise value = noise.noise();
        if (value != null) {
            NoiseBatch.normal(((ProgrammedNoise) value).sleep$program(), provider, array,
                xzScale, yScale, null, null, null);
            ci.cancel();
        }
    }
}
