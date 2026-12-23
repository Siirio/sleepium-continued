package dev.lull.nat;

import dev.lull.nat.mixin.ImprovedNoiseAccessor;
import dev.lull.nat.mixin.PerlinNoiseAccessor;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

/** The game's noise objects as {@link NoisePrograms} input, through this package's accessor mixins. */
public final class NoiseSources {
    private NoiseSources() {}

    private static NoisePrograms.Octave octave(ImprovedNoise noise) {
        if (noise == null) return null;
        return new NoisePrograms.Octave(noise.xo, noise.yo, noise.zo, ((ImprovedNoiseAccessor) (Object) noise).sleep$p());
    }

    public static NoisePrograms.Perlin perlin(PerlinNoise noise) {
        PerlinNoiseAccessor access = (PerlinNoiseAccessor) noise;
        ImprovedNoise[] levels = access.sleep$noiseLevels();
        NoisePrograms.Octave[] octaves = new NoisePrograms.Octave[levels.length];
        double[] amplitudes = new double[levels.length];
        for (int i = 0; i < levels.length; i++) {
            octaves[i] = octave(levels[i]);
            amplitudes[i] = access.sleep$amplitudes().getDouble(i);
        }
        return new NoisePrograms.Perlin(octaves, amplitudes, access.sleep$lowestFreqInputFactor(),
                access.sleep$lowestFreqValueFactor());
    }

    /** The first {@code count} octaves as {@code getOctaveNoise} numbers them, or null when it has fewer. */
    public static NoisePrograms.Octave[] numbered(PerlinNoise noise, int count) {
        if (((PerlinNoiseAccessor) noise).sleep$noiseLevels().length < count) return null;
        NoisePrograms.Octave[] octaves = new NoisePrograms.Octave[count];
        for (int i = 0; i < count; i++) octaves[i] = octave(noise.getOctaveNoise(i));
        return octaves;
    }
}
