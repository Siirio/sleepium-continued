package dev.lull.nat.mixin;

import dev.lull.nat.NoiseBatch;
import dev.lull.nat.NoisePrograms;
import dev.lull.nat.NoiseSources;
import dev.lull.nat.ProgrammedNoise;
import java.nio.ByteBuffer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** The 3D base noise (40 octaves a point): a whole array in one native call. */
@Mixin(BlendedNoise.class)
public abstract class BlendedNoiseBatchMixin implements DensityFunction.SimpleFunction, ProgrammedNoise {
    @Shadow @Final private PerlinNoise minLimitNoise;
    @Shadow @Final private PerlinNoise maxLimitNoise;
    @Shadow @Final private PerlinNoise mainNoise;
    @Shadow @Final private double xzMultiplier;
    @Shadow @Final private double yMultiplier;
    @Shadow @Final private double xzFactor;
    @Shadow @Final private double yFactor;
    @Shadow @Final private double smearScaleMultiplier;

    @Unique private volatile ByteBuffer sleep$program;

    @Override
    public void fillArray(double[] array, DensityFunction.ContextProvider provider) {
        // a subclass may change compute: only the exact class is the vanilla maths
        if (((Object) this).getClass() == BlendedNoise.class) {
            NoiseBatch.blended(sleep$program(), provider, array);
        } else {
            provider.fillAllDirectly(array, this);
        }
    }

    @Override
    public ByteBuffer sleep$program() {
        ByteBuffer program = sleep$program;
        if (program == null) {
            NoisePrograms.Octave[] main = NoiseSources.numbered(mainNoise, 8);
            NoisePrograms.Octave[] lower = NoiseSources.numbered(minLimitNoise, 16);
            NoisePrograms.Octave[] upper = NoiseSources.numbered(maxLimitNoise, 16);
            if (main == null || lower == null || upper == null) {
                throw new IllegalStateException("a BlendedNoise with fewer octaves than vanilla's 8, 16 and 16");
            }
            program = NoisePrograms.blended(new NoisePrograms.BlendedFactors(xzMultiplier, yMultiplier, xzFactor,
                    yFactor, smearScaleMultiplier), main, lower, upper);
            sleep$program = program;
        }
        return program;
    }
}
