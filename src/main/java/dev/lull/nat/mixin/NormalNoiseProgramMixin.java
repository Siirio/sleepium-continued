package dev.lull.nat.mixin;

import dev.lull.nat.NoisePrograms;
import dev.lull.nat.NoiseSources;
import dev.lull.nat.ProgrammedNoise;
import java.nio.ByteBuffer;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Keeps each noise's program with it, written on first use (two threads may both write it: the same bytes).
 */
@Mixin(NormalNoise.class)
public abstract class NormalNoiseProgramMixin implements ProgrammedNoise {
    @Shadow @Final private PerlinNoise first;
    @Shadow @Final private PerlinNoise second;
    @Shadow @Final private double valueFactor;

    @Unique private volatile ByteBuffer sleep$program;

    @Override
    public ByteBuffer sleep$program() {
        ByteBuffer program = sleep$program;
        if (program == null) {
            program = NoisePrograms.normal(NoiseSources.perlin(first), NoiseSources.perlin(second), valueFactor);
            sleep$program = program;
        }
        return program;
    }
}
