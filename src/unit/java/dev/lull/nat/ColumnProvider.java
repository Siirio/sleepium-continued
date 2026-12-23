package dev.lull.nat;

import net.minecraft.world.level.levelgen.DensityFunction;

/** A column of points as vanilla's slice provider gives them: a context per index, a fill that calls compute. */
record ColumnProvider(int x, int y0, int step, int z) implements DensityFunction.ContextProvider {
    @Override
    public DensityFunction.FunctionContext forIndex(int index) {
        return new DensityFunction.SinglePointContext(x, y0 + index * step, z);
    }

    @Override
    public void fillAllDirectly(double[] array, DensityFunction function) {
        for (int i = 0; i < array.length; i++) array[i] = function.compute(forIndex(i));
    }
}
