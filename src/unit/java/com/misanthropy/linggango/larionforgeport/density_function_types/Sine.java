package com.misanthropy.linggango.larionforgeport.density_function_types;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Developer check only: {@code larionforgeport:sine} as its class file has it ({@code Math.sin}, bounds -1 and 1). */
public record Sine(DensityFunction input) implements DensityFunction {
    private static final com.mojang.serialization.MapCodec<Sine> MAP_CODEC =
            RecordCodecBuilder.mapCodec(i -> i.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(Sine::input))
                    .apply(i, Sine::new));
    public static final KeyDispatchDataCodec<Sine> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    @Override
    public double compute(FunctionContext context) {
        return Math.sin(input.compute(context));
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        input.fillArray(array, provider);
        for (int i = 0; i < array.length; i++) array[i] = Math.sin(array[i]);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new Sine(input.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return -1.0;
    }

    @Override
    public double maxValue() {
        return 1.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
