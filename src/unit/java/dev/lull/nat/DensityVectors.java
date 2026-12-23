package dev.lull.nat;

import com.google.common.collect.ImmutableList;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.Holder;
import net.minecraft.util.CubicSpline;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The density cases of native/selftest/vectors.bin: hand-built trees of vanilla's own {@code DensityFunctions} objects,
 * one family of ops each, compiled by {@link DensityColumn} (the same compiler the game runs), with the values vanilla's
 * {@code compute} gives at every point. The library runs them at every start and must give the same bits
 * (native/src/selftest.rs {@code density_case}).
 *
 * <p>The file cannot hold an address: the programs are written with the number of the blob they point to (1 and up) in
 * the address field, and the library puts the real address in at load.
 */
final class DensityVectors {
    private static final int COUNT = 256;
    private static final int X = 123_456, Y0 = -192, STEP = 2, Z = -98_765;

    private DensityVectors() {}

    /** Collects the programs' blobs in the order they are asked for, numbered from 1. */
    private static final class Numbering implements DensityColumn.Programs {
        final List<ByteBuffer> blobs = new ArrayList<>();

        @Override
        public ByteBuffer normal(NormalNoise noise) {
            return NativeExactness.programNormal(noise);
        }

        @Override
        public ByteBuffer blended(BlendedNoise noise) {
            return NativeExactness.programBlended(noise);
        }

        @Override
        public long address(ByteBuffer program) {
            blobs.add(program);
            return blobs.size();
        }

        /** the stand-ins of src/unit (LarionExact checks the hashes of the real jar's classes) */
        @Override
        public boolean larion(Class<?> type) {
            return LarionOps.kind(type) != null;
        }
    }

    /** A function the compiler does not know: it stays a Java input and is filled by its own fillArray. */
    private record Tilt() implements DensityFunction.SimpleFunction {
        @Override
        public double compute(FunctionContext context) {
            return context.blockY() * 0.37 - 5.0;
        }

        @Override
        public double minValue() {
            return -1000.0;
        }

        @Override
        public double maxValue() {
            return 1000.0;
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(this);
        }

        @Override
        public net.minecraft.util.KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException("a test function");
        }
    }

    private static DensityFunction.NoiseHolder holder(long seed, int first, double... amplitudes) {
        double[] rest = java.util.Arrays.copyOfRange(amplitudes, 1, amplitudes.length);
        return new DensityFunction.NoiseHolder(Holder.direct(new NormalNoise.NoiseParameters(first, amplitudes[0], rest)),
                NormalNoise.create(new XoroshiroRandomSource(seed), first, amplitudes));
    }

    /** y itself for |y| up to 2048, exactly. */
    private static final DensityFunction WIDE = DensityFunctions.yClampedGradient(-2048, 2048, -2048.0, 2048.0);

    private static DensityFunction constant(double value) {
        return DensityFunctions.constant(value);
    }

    /** Every op that needs no noise: arithmetic, the one-argument maps, clamp, range choice, gradients, a java input, a y-free scalar. */
    private static DensityFunction arithmetic() {
        DensityFunction y = DensityFunctions.yClampedGradient(-64, 320, -1.0, 1.0);
        DensityFunction input = new Tilt();
        DensityFunction flat = new DensityFunctions.Noise(holder(101, -7, 1.0, 1.0, 0.5, 0.0, 0.25), 0.37, 0.0);
        DensityFunction a = DensityFunctions.add(DensityFunctions.mul(WIDE, constant(0.0123)), input);
        DensityFunction b = DensityFunctions.mul(a, y.square());
        DensityFunction c = DensityFunctions.min(b, DensityFunctions.add(a.abs(), constant(0.3)));
        DensityFunction d = DensityFunctions.max(DensityFunctions.add(c, flat), DensityFunctions.mul(y.cube(), constant(2.5)));
        DensityFunction range = DensityFunctions.rangeChoice(y, -0.3, 0.6, constant(1.25),
                DensityFunctions.add(constant(-0.5), DensityFunctions.mul(y, y)));
        // a product with a zero left factor takes vanilla's short cut: y is 0.0 at y = 128
        DensityFunction zero = DensityFunctions.mul(DensityFunctions.yClampedGradient(120, 136, -8.0, 8.0), a);
        // the compiler only takes a tree with noise or a spline in it: a small noise term
        DensityFunction grain = DensityFunctions.mul(new DensityFunctions.Noise(holder(107, -5, 1.0, 0.5), 0.1, 0.3), constant(0.001));
        return DensityFunctions.add(DensityFunctions.add(range, d.clamp(-0.7, 0.9)),
                DensityFunctions.add(zero, DensityFunctions.add(grain,
                        DensityFunctions.add(a.halfNegative(), DensityFunctions.add(a.quarterNegative(), y.squeeze())))));
    }

    /** The noise ops: noise, shifted noise with a shift, a weird scaled sampler of both mappers, blended noise. */
    private static DensityFunction noises() {
        DensityFunction gradient = DensityFunctions.yClampedGradient(-64, 320, -1.2, 1.2);
        DensityFunction noise = new DensityFunctions.Noise(holder(102, -9, 1.0, 0.75, 0.5, 0.25), 0.5, 1.5);
        DensityFunction shift = new DensityFunctions.Shift(holder(103, -3, 1.0, 1.0, 0.0, 0.5));
        DensityFunction shifted = new DensityFunctions.ShiftedNoise(shift, DensityFunctions.mul(WIDE, constant(0.02)),
                constant(2.0), 0.25, 0.8, holder(104, -8, 1.0, 0.5, 0.5));
        DensityFunction weird1 = new DensityFunctions.WeirdScaledSampler(gradient, holder(105, -6, 1.0, 1.0, 1.0),
                DensityFunctions.WeirdScaledSampler.RarityValueMapper.TYPE1);
        DensityFunction weird2 = new DensityFunctions.WeirdScaledSampler(gradient, holder(106, -6, 1.0, 1.0, 1.0),
                DensityFunctions.WeirdScaledSampler.RarityValueMapper.TYPE2);
        BlendedNoise blended = BlendedNoise.createUnseeded(0.25, 0.125, 80, 160, 8).withNewRandom(new XoroshiroRandomSource(13));
        return DensityFunctions.add(DensityFunctions.add(noise, shifted),
                DensityFunctions.add(weird1, DensityFunctions.add(weird2, DensityFunctions.mul(blended, constant(0.01)))));
    }

    private static DensityFunctions.Spline.Coordinate coordinate(double scale, double offset) {
        return new DensityFunctions.Spline.Coordinate(
                Holder.direct(DensityFunctions.add(DensityFunctions.mul(WIDE, constant(scale)), constant(offset))));
    }

    private static CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> constantSpline(float value) {
        return CubicSpline.constant(value);
    }

    private static CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> multipoint(
            DensityFunctions.Spline.Coordinate coordinate, float[] locations,
            List<CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate>> values, float[] derivatives) {
        return new CubicSpline.Multipoint<>(coordinate, locations, ImmutableList.copyOf(values), derivatives,
                Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
    }

    /** Three levels, a sub-spline used twice, points below the first and above the last location with derivatives. */
    static DensityFunction spline() {
        var inner = multipoint(coordinate(0.01, 0.2), new float[] {-1.0F, 0.0F, 1.0F},
                List.of(constantSpline(0.5F), constantSpline(-0.25F), constantSpline(1.0F)), new float[] {0.3F, -0.6F, 0.8F});
        var middle = multipoint(coordinate(0.005, 0.1), new float[] {-0.5F, 0.2F, 0.6F},
                List.of(constantSpline(1.5F), inner, constantSpline(-0.3F)), new float[] {0.25F, 0.4F, -0.2F});
        var top = multipoint(coordinate(0.004, 0.0), new float[] {-0.6F, 0.1F, 0.7F},
                List.of(middle, constantSpline(0.9F), middle), new float[] {0.1F, 0.0F, 0.5F});
        return new DensityFunctions.Spline(top);
    }

    /** Appends the count word, a pad word and the cases. */
    static void add(ByteArrayOutputStream out) {
        List<DensityFunction> trees = new ArrayList<>(List.of(arithmetic(), noises(), spline()));
        trees.addAll(more());
        NativeExactness.put(out, trees.size());
        NativeExactness.put(out, 0);
        Set<Integer> ops = new TreeSet<>();
        for (DensityFunction tree : trees) out.writeBytes(vectorCase(tree, ops));
        // every op the kernel has must be in a case; a new op without one fails the file's writing
        for (int op = 0; op < 64; op++) {
            if (knownOp(op) && !ops.contains(op)) throw new AssertionError("op " + op + " is in no density case");
        }
        System.out.println("density vector cases: " + trees.size() + ", ops covered " + ops);
    }

    /** More cases of other ops: Larion's signum, div and sqrt over y-reading inputs, one of them a spline's coordinate. */
    private static List<DensityFunction> more() {
        DensityFunction slope = DensityFunctions.add(DensityFunctions.mul(WIDE, constant(0.05)), constant(-2.0));
        DensityFunction wave = DensityFunctions.add(DensityFunctions.mul(WIDE, constant(-0.07)), constant(1.5));
        // y = 0 gives a zero divisor, so the division's answer 0 is in the case
        DensityFunction quotient = new com.misanthropy.linggango.larionforgeport.density_function_types.Division(slope, WIDE);
        DensityFunction root = new com.misanthropy.linggango.larionforgeport.density_function_types.Sqrt(wave);
        DensityFunction sign = new com.misanthropy.linggango.larionforgeport.density_function_types.Signum(slope);
        var shape = multipoint(new DensityFunctions.Spline.Coordinate(Holder.direct(quotient)), new float[] {-2.0F, 0.0F, 2.0F},
                List.of(constantSpline(-1.0F), constantSpline(0.25F), constantSpline(1.5F)), new float[] {0.1F, 0.0F, -0.3F});
        return List.of(DensityFunctions.add(new DensityFunctions.Spline(shape), DensityFunctions.add(sign,
                DensityFunctions.add(root, DensityFunctions.mul(DensityFunctions.min(quotient, root), constant(0.5))))));
    }

    private static boolean knownOp(int op) {
        return op <= 26;
    }

    private static Object get(Object owner, String name) {
        try {
            Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(name, e);
        }
    }

    private static byte[] vectorCase(DensityFunction root, Set<Integer> ops) {
        Numbering numbering = new Numbering();
        String[] why = new String[1];
        DensityColumn column = DensityColumn.compile(root, true, numbering, type -> false, reason -> why[0] = reason);
        if (column == null) throw new AssertionError("a density vector case did not compile: " + why[0] + " in " + root);
        long[] code = (long[]) get(column, "code");
        DensityFunction[] scalars = (DensityFunction[]) get(column, "scalars");
        DensityFunction[] inputs = (DensityFunction[]) get(column, "inputs");
        ColumnProvider provider = new ColumnProvider(X, Y0, STEP, Z);
        DensityFunction.FunctionContext first = provider.forIndex(0);
        double[] expected = new double[COUNT];
        for (int i = 0; i < COUNT; i++) {
            expected[i] = root.compute(provider.forIndex(i));
            // a NaN's bits are not fixed by Java
            if (Double.isNaN(expected[i])) throw new AssertionError("a density vector case gives NaN at point " + i);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NativeExactness.put(out, code.length / 6);
        NativeExactness.put(out, COUNT);
        NativeExactness.put(out, scalars.length);
        NativeExactness.put(out, inputs.length);
        NativeExactness.put(out, numbering.blobs.size());
        NativeExactness.put(out, 0);
        NativeExactness.put(out, 0);
        NativeExactness.put(out, 0);
        NativeExactness.put(out, X);
        NativeExactness.put(out, Y0);
        NativeExactness.put(out, STEP);
        NativeExactness.put(out, Z);
        for (ByteBuffer blob : numbering.blobs) {
            byte[] bytes = NativeExactness.bytes(blob);
            NativeExactness.put(out, bytes.length);
            NativeExactness.put(out, 0);
            NativeExactness.bytes(out, bytes);
        }
        ByteBuffer program = ByteBuffer.allocate(code.length * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (long word : code) program.putLong(word);
        NativeExactness.bytes(out, program.array());
        for (int i = 0; i < code.length / 6; i++) ops.add((int) code[i * 6]);
        ByteBuffer values = ByteBuffer.allocate((scalars.length + inputs.length * COUNT + COUNT) * 8).order(ByteOrder.LITTLE_ENDIAN);
        for (DensityFunction scalar : scalars) values.putDouble(scalar.compute(first));
        for (DensityFunction input : inputs) {
            double[] array = new double[COUNT];
            input.fillArray(array, provider);
            for (double v : array) values.putDouble(v);
        }
        for (double v : expected) values.putLong(Double.doubleToRawLongBits(v));
        NativeExactness.bytes(out, values.array());
        return out.toByteArray();
    }
}
