package dev.lull.nat;

import com.google.common.collect.ImmutableList;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.util.CubicSpline;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The native SPLINE against vanilla's own {@code CubicSpline.Multipoint} objects ({@code DensityFunctions.Spline}):
 * random trees up to four levels deep, whose coordinates read y (as affine functions of it, so a location can be hit
 * exactly, and with an infinite factor, so a coordinate can be NaN), values and derivatives of all sizes, zero
 * derivatives of both signs. Expected values are vanilla's {@code compute} at every point of the column.
 */
final class SplineExact {
    private SplineExact() {}

    static void check(SplittableRandom r, BiConsumer<String, double[][]> compare, Consumer<String> fail) {
        DensityColumn.Programs none = new DensityColumn.Programs() {
            @Override
            public ByteBuffer normal(NormalNoise noise) {
                throw new AssertionError("no noise in a spline tree");
            }

            @Override
            public ByteBuffer blended(BlendedNoise noise) {
                throw new AssertionError("no blended noise in a spline tree");
            }
        };
        int trees = 0, points = 0;
        for (int tree = 0; tree < 800; tree++) {
            int step = 1 + r.nextInt(16);
            int y0 = r.nextInt(-125, 110) * step;
            int count = 1 + r.nextInt(130);
            int x = r.nextInt(-30_000_000, 30_000_000), z = r.nextInt(-30_000_000, 30_000_000);
            double[] ys = new double[count];
            for (int i = 0; i < count; i++) ys[i] = y0 + (double) i * step;
            DensityFunction root = new DensityFunctions.Spline(level(r, ys, 3));
            DensityColumn column = DensityColumn.compile(root, true, none, type -> false);
            if (column == null) {
                fail.accept("spline tree " + tree + " did not compile");
                continue;
            }
            double[] expected = new double[count], actual = new double[count];
            for (int i = 0; i < count; i++) expected[i] = root.compute(new DensityFunction.SinglePointContext(x, (int) ys[i], z));
            column.fill(actual, new ColumnProvider(x, y0, step, z));
            compare.accept("spline tree " + tree + " (" + column.describe() + ")", new double[][] {expected, actual});
            trees++;
            points += count;
        }
        System.out.println("spline trees equal: " + trees + " trees, " + points + " points");
    }

    private static final DensityFunction Y = DensityFunctions.yClampedGradient(-2048, 2048, -2048.0, 2048.0);

    /** A coordinate: an affine function of y; {@code at} says which y each location is taken at. */
    private static CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> level(SplittableRandom r,
            double[] ys, int depth) {
        double[] factors = {1.0, 0.25, 0.01, 3.0, -2.0, -1.0, 1e-9, 1e300, Double.POSITIVE_INFINITY};
        double factor = r.nextInt(4) == 0 ? factors[r.nextInt(factors.length)] : factors[r.nextInt(5)];
        double offset = r.nextInt(3) == 0 ? 0.0 : r.nextDouble(-50, 50);
        DensityFunction function = DensityFunctions.add(DensityFunctions.mul(Y, DensityFunctions.constant(factor)),
                DensityFunctions.constant(offset));
        // the locations: coordinates at sampled points of the column, so a point can sit exactly on one
        int n = 1 + r.nextInt(6);
        List<Float> locations = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            double y = ys[r.nextInt(ys.length)];
            double c = y * factor + offset;
            float location = Double.isFinite(c) ? (float) c : (float) r.nextDouble(-5, 5);
            if (r.nextInt(3) == 0) location = r.nextBoolean() ? Math.nextUp(location) : Math.nextDown(location);
            if (!locations.contains(location)) locations.add(location);
        }
        locations.sort(Float::compare);
        int m = locations.size();
        float[] loc = new float[m], derivative = new float[m];
        List<CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate>> values = new ArrayList<>();
        for (int k = 0; k < m; k++) {
            loc[k] = locations.get(k);
            derivative[k] = switch (r.nextInt(4)) {
                case 0 -> 0.0F;
                case 1 -> -0.0F;
                case 2 -> (float) r.nextDouble(-4, 4);
                default -> (float) r.nextDouble(-300, 300);
            };
            values.add(depth > 0 && r.nextInt(3) == 0 ? level(r, ys, depth - 1)
                    : CubicSpline.constant(r.nextInt(5) == 0 ? (float) r.nextDouble(-1e30, 1e30) : (float) r.nextDouble(-5, 5)));
        }
        // minValue and maxValue are only read when the spline is built; evaluation never uses them
        return new CubicSpline.Multipoint<>(new DensityFunctions.Spline.Coordinate(Holder.direct(function)), loc,
                ImmutableList.copyOf(values), derivative, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
    }
}
