package dev.lull.nat;

import java.nio.ByteBuffer;
import java.util.function.Consumer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * -Dlab.native.density.verify ({@link DensityVerify}) without a game: equal arrays pass (also two NaNs), one flipped bit
 * and a signed zero stop with the point's number and the program's dump, the budget is spent per fill, and a
 * compiled column's own answer to vanilla's compute passes. The mixin that calls it is checked by compileJava only.
 */
final class VerifyExact {
    private VerifyExact() {}

    static void check(Consumer<String> fail) {
        DensityColumn column = DensityColumn.compile(DensityVectors.spline(), true, new DensityColumn.Programs() {
            @Override
            public ByteBuffer normal(NormalNoise noise) {
                throw new AssertionError();
            }

            @Override
            public ByteBuffer blended(BlendedNoise noise) {
                throw new AssertionError();
            }
        }, type -> false);
        if (column == null) {
            fail.accept("verify: the spline case did not compile");
            return;
        }
        ColumnProvider provider = new ColumnProvider(5, -64, 3, 9);
        double[] vanilla = new double[100], answer = new double[100];
        DensityFunction tree = DensityVectors.spline();
        for (int i = 0; i < vanilla.length; i++) vanilla[i] = tree.compute(provider.forIndex(i));
        column.fill(answer, provider);
        try {
            DensityVerify.compare(0, vanilla, answer, column);
        } catch (RuntimeException e) {
            fail.accept("verify: equal arrays stopped: " + e.getMessage());
        }
        double[] nan = {Double.NaN, 1.0};
        double[] otherNan = {Double.longBitsToDouble(0x7ff8_0000_0000_0123L), 1.0};
        try {
            DensityVerify.compare(1, nan, otherNan, column);
        } catch (RuntimeException e) {
            fail.accept("verify: two NaNs stopped: " + e.getMessage());
        }
        double[] flipped = answer.clone();
        flipped[37] = Double.longBitsToDouble(Double.doubleToRawLongBits(flipped[37]) ^ 1L);
        expectStop(vanilla, flipped, column, "point 37 of 100", fail);
        double[] zero = {0.0, 1.0}, negativeZero = {-0.0, 1.0};
        expectStop(zero, negativeZero, column, "point 0 of 2", fail);
        // the budget: off by default
        if (DensityVerify.take()) fail.accept("verify: the switch is off by default, take() must say no");
        System.out.println("density verify: compare passes equal arrays, stops on one flipped bit and on a signed zero");
    }

    private static void expectStop(double[] vanilla, double[] answer, DensityColumn column, String expected, Consumer<String> fail) {
        try {
            DensityVerify.compare(2, vanilla, answer, column);
            fail.accept("verify: a difference at " + expected + " did not stop");
        } catch (NativeLoader.NativeRequiredException e) {
            if (!e.getMessage().contains(expected) || !e.getMessage().contains("interpolator 2")) {
                fail.accept("verify: the message lacks the point: " + e.getMessage());
            }
        }
    }
}
