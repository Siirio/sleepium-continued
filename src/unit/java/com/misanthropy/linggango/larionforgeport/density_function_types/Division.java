package com.misanthropy.linggango.larionforgeport.density_function_types;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Developer check only: {@code larionforgeport:div} as its class file has it: 0 where the divisor is exactly 0, else
 * the quotient; the bounds are copied from the class file's own interval arithmetic.
 */
public record Division(DensityFunction argument1, DensityFunction argument2) implements DensityFunction {
    private static final com.mojang.serialization.MapCodec<Division> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument1").forGetter(Division::argument1),
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument2").forGetter(Division::argument2))
                    .apply(i, Division::new));
    public static final KeyDispatchDataCodec<Division> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    @Override
    public double compute(FunctionContext context) {
        double a = argument1.compute(context);
        double b = argument2.compute(context);
        return b == 0.0 ? 0.0 : a / b;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        argument1.fillArray(array, provider);
        double[] second = new double[array.length];
        argument2.fillArray(second, provider);
        for (int i = 0; i < array.length; i++) array[i] = second[i] == 0.0 ? 0.0 : array[i] / second[i];
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new Division(argument1.mapAll(visitor), argument2.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        double aMin = argument1.minValue(), aMax = argument1.maxValue(), bMin = argument2.minValue(), bMax = argument2.maxValue();
        if (bMin <= 0.0 && bMax >= 0.0) {
            if (bMin == 0.0 && bMax == 0.0) return 0.0;
            double result = 0.0;
            if (bMax > 0.0) {
                if (aMin < 0.0) result = -1000000.0;
                else result = Math.min(result, aMin / bMax);
            }
            if (bMin < 0.0) {
                if (aMax > 0.0) result = -1000000.0;
                else result = Math.min(result, aMax / bMin);
            }
            return result;
        }
        return Math.min(Math.min(aMin / bMin, aMin / bMax), Math.min(aMax / bMin, aMax / bMax));
    }

    @Override
    public double maxValue() {
        double aMin = argument1.minValue(), aMax = argument1.maxValue(), bMin = argument2.minValue(), bMax = argument2.maxValue();
        if (bMin <= 0.0 && bMax >= 0.0) {
            if (bMin == 0.0 && bMax == 0.0) return 0.0;
            double result = 0.0;
            if (bMax > 0.0) {
                if (aMax > 0.0) result = 1000000.0;
                else result = Math.max(result, aMax / bMax);
            }
            if (bMin < 0.0) {
                if (aMin < 0.0) result = 1000000.0;
                else result = Math.max(result, aMin / bMin);
            }
            return result;
        }
        return Math.max(Math.max(aMin / bMin, aMin / bMax), Math.max(aMax / bMin, aMax / bMax));
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
