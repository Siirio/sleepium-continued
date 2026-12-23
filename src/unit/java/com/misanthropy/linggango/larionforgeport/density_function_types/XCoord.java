package com.misanthropy.linggango.larionforgeport.density_function_types;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Developer check only: {@code larionforgeport:x} as its class file has it: the block's x coordinate clamped to plus or minus 3.0E7. */
public final class XCoord implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<XCoord> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(new XCoord()));

    @Override
    public double compute(FunctionContext context) {
        return Math.min(Math.max((double) context.blockX(), minValue()), maxValue());
    }

    @Override
    public double minValue() {
        return -3.0E7;
    }

    @Override
    public double maxValue() {
        return 3.0E7;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
