package dev.lull.nat.mixin;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PerlinNoise.class)
public interface PerlinNoiseAccessor {
    @Accessor("noiseLevels")
    ImprovedNoise[] sleep$noiseLevels();

    @Accessor("amplitudes")
    DoubleList sleep$amplitudes();

    @Accessor("lowestFreqInputFactor")
    double sleep$lowestFreqInputFactor();

    @Accessor("lowestFreqValueFactor")
    double sleep$lowestFreqValueFactor();
}
