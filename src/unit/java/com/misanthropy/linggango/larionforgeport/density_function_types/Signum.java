package com.misanthropy.linggango.larionforgeport.density_function_types;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Developer check only, never shipped: Larion Forge Port 0.7's {@code larionforgeport:signum}, rewritten from its
 * class file (javap of larionforgeport-0.7-all.jar: compute and fillArray are {@code Math.signum}, the bounds are
 * {@code Math.signum} of the input's bounds). The jar's own classes cannot load in a plain JVM (SRG names, Forge), so
 * the harness registers this one under the same class name.
 */
public record Signum(DensityFunction input) implements DensityFunction {
    private static final com.mojang.serialization.MapCodec<Signum> MAP_CODEC =
            RecordCodecBuilder.mapCodec(i -> i.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(Signum::input))
                    .apply(i, Signum::new));
    public static final KeyDispatchDataCodec<Signum> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    @Override
    public double compute(FunctionContext context) {
        return Math.signum(input.compute(context));
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        input.fillArray(array, provider);
        for (int i = 0; i < array.length; i++) array[i] = Math.signum(array[i]);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new Signum(input.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return Math.signum(input.minValue());
    }

    @Override
    public double maxValue() {
        return Math.signum(input.maxValue());
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
