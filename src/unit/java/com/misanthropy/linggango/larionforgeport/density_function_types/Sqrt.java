package com.misanthropy.linggango.larionforgeport.density_function_types;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Developer check only: {@code larionforgeport:sqrt} as its class file has it (0 where the input is not above 0). */
public record Sqrt(DensityFunction df) implements DensityFunction {
    private static final com.mojang.serialization.MapCodec<Sqrt> MAP_CODEC =
            RecordCodecBuilder.mapCodec(i -> i.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(Sqrt::df))
                    .apply(i, Sqrt::new));
    public static final KeyDispatchDataCodec<Sqrt> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private static double root(double d) {
        return d <= 0.0 ? 0.0 : Math.sqrt(d);
    }

    @Override
    public double compute(FunctionContext context) {
        return root(df.compute(context));
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        df.fillArray(array, provider);
        for (int i = 0; i < array.length; i++) array[i] = root(array[i]);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new Sqrt(df.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return root(df.minValue());
    }

    @Override
    public double maxValue() {
        return root(df.maxValue());
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
