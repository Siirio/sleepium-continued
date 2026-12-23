package dev.lull.nat;

import com.google.common.collect.ImmutableList;
import com.misanthropy.linggango.larionforgeport.density_function_types.Division;
import com.misanthropy.linggango.larionforgeport.density_function_types.Signum;
import com.misanthropy.linggango.larionforgeport.density_function_types.Sine;
import com.misanthropy.linggango.larionforgeport.density_function_types.Sqrt;
import com.misanthropy.linggango.larionforgeport.density_function_types.XCoord;
import com.misanthropy.linggango.larionforgeport.density_function_types.ZCoord;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.SplittableRandom;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.zip.ZipFile;
import net.minecraft.core.Holder;
import net.minecraft.util.CubicSpline;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Larion's signum, div and sqrt in the native column against the maths of the mod's own class files (the stand-ins of
 * src/unit/java/com/misanthropy, written from the javap of larionforgeport-0.7-all.jar): random trees of them over
 * y-reading inputs, with zeros, signed zeros, NaN, infinities and a divisor that is 0 at some points, as short-cut
 * branches, spline coordinates and plain terms. Also: the class hashes recorded in {@link LarionOps} against the
 * real jar's class files (when the jar is among the -Pexact.datapack jars).
 */
final class LarionExact {
    private LarionExact() {}

    private static final DensityFunction Y = DensityFunctions.yClampedGradient(-2048, 2048, -2048.0, 2048.0);

    static void check(SplittableRandom r, BiConsumer<String, double[][]> compare, Consumer<String> fail) {
        DensityColumn.Programs programs = new DensityColumn.Programs() {
            @Override
            public ByteBuffer normal(NormalNoise noise) {
                throw new AssertionError();
            }

            @Override
            public ByteBuffer blended(BlendedNoise noise) {
                throw new AssertionError();
            }

            @Override
            public boolean larion(Class<?> type) {
                return LarionOps.kind(type) != null;
            }
        };
        int trees = 0, points = 0, sines = 0;
        for (int tree = 0; tree < 600; tree++) {
            int step = 1 + r.nextInt(8);
            int y0 = r.nextInt(-125, 110) * step;
            int count = 1 + r.nextInt(130);
            int x = r.nextInt(-30_000_000, 30_000_000), z = r.nextInt(-30_000_000, 30_000_000);
            ColumnProvider provider = new ColumnProvider(x, y0, step, z);
            DensityFunction root = new DensityFunctions.Spline(spline(r, 2, y0, step));
            // a tree outside a spline: short-cut branches over them
            root = DensityFunctions.add(root, DensityFunctions.rangeChoice(generate(r, 3), -0.5, 0.75, generate(r, 2), generate(r, 2)));
            if (tree % 7 == 0) {
                // a sine over a y-reading input is not ported: a Java input at every point, same bits
                root = DensityFunctions.add(root, new Sine(generate(r, 2)));
                sines++;
            }
            if (tree % 5 == 0) {
                // x and z read no y: one value per column
                root = DensityFunctions.add(root, DensityFunctions.mul(new XCoord(), new ZCoord()));
            }
            DensityColumn column = DensityColumn.compile(root, true, programs, type -> false);
            if (column == null) {
                fail.accept("larion tree " + tree + " did not compile");
                continue;
            }
            double[] expected = new double[count], actual = new double[count];
            for (int i = 0; i < count; i++) expected[i] = root.compute(provider.forIndex(i));
            column.fill(actual, provider);
            compare.accept("larion tree " + tree + " (" + column.describe() + ")", new double[][] {expected, actual});
            trees++;
            points += count;
        }
        System.out.println("larion trees equal: " + trees + " trees (" + sines + " with a sine kept in Java), " + points + " points");
    }

    /** An affine function of y whose zero lies inside typical columns, sometimes infinite or NaN-making. */
    private static DensityFunction affine(SplittableRandom r) {
        double[] factors = {1.0, 0.25, 0.01, 3.0, -2.0, -1.0, 1e-9, 0.0, Double.POSITIVE_INFINITY};
        double factor = factors[r.nextInt(r.nextInt(5) == 0 ? factors.length : 5)];
        double offset = r.nextInt(3) == 0 ? 0.0 : r.nextInt(-40, 40) * 1.0;
        return DensityFunctions.add(DensityFunctions.mul(Y, DensityFunctions.constant(factor)), DensityFunctions.constant(offset));
    }

    private static DensityFunction generate(SplittableRandom r, int depth) {
        if (depth == 0) return affine(r);
        return switch (r.nextInt(8)) {
            case 0 -> new Signum(generate(r, depth - 1));
            case 1 -> new Sqrt(generate(r, depth - 1));
            case 2 -> new Division(generate(r, depth - 1), generate(r, depth - 1));
            case 3 -> new Division(generate(r, depth - 1), affine(r));
            case 4 -> DensityFunctions.add(generate(r, depth - 1), generate(r, depth - 1));
            case 5 -> DensityFunctions.mul(generate(r, depth - 1), generate(r, depth - 1));
            case 6 -> DensityFunctions.min(generate(r, depth - 1), generate(r, depth - 1));
            default -> DensityFunctions.max(generate(r, depth - 1), generate(r, depth - 1));
        };
    }

    private static CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> spline(SplittableRandom r,
            int depth, int y0, int step) {
        int n = 1 + r.nextInt(5);
        float[] locations = new float[n], derivatives = new float[n];
        float at = (float) r.nextDouble(-4, 1);
        var values = ImmutableList.<CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate>>builder();
        for (int k = 0; k < n; k++) {
            locations[k] = at;
            at += (float) r.nextDouble(0.01, 3.0);
            derivatives[k] = r.nextInt(3) == 0 ? 0.0F : (float) r.nextDouble(-5, 5);
            values.add(depth > 0 && r.nextInt(3) == 0 ? spline(r, depth - 1, y0, step) : CubicSpline.constant((float) r.nextDouble(-3, 3)));
        }
        return new CubicSpline.Multipoint<>(new DensityFunctions.Spline.Coordinate(Holder.direct(generate(r, 2))), locations,
                values.build(), derivatives, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
    }

    /** The recorded hashes against the class files of the real jar, and a changed byte against them. */
    static void hashes(File jar, Consumer<String> fail) throws IOException {
        int matched = 0;
        try (ZipFile zip = new ZipFile(jar)) {
            for (String name : new String[] {"Signum", "Division", "Sqrt", "Sine", "XCoord", "ZCoord"}) {
                var entry = zip.getEntry("com/misanthropy/linggango/larionforgeport/density_function_types/" + name + ".class");
                if (entry == null) {
                    fail.accept("larion hashes: " + jar.getName() + " has no " + name);
                    continue;
                }
                byte[] bytes = zip.getInputStream(entry).readAllBytes();
                if (!LarionOps.matches(name, bytes)) fail.accept("larion hashes: " + name + " of " + jar.getName() + " is not the recorded version");
                bytes[bytes.length / 2] ^= 1;
                if (LarionOps.matches(name, bytes)) fail.accept("larion hashes: a changed " + name + " still matches");
                matched++;
            }
        }
        System.out.println("larion class hashes of " + jar.getName() + " equal the recorded ones: " + matched + " of 6");
    }
}
