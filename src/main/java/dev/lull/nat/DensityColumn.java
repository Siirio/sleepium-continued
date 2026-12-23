package dev.lull.nat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.util.CubicSpline;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * One interpolator's density tree as a program for native/src/density.rs: a whole noise column (the points share x and
 * z and step along y) in one native call, vanilla's doubles bit for bit ({@code gradlew nativeExact}).
 *
 * <p>Three kinds of node. Vanilla's own arithmetic and noise become instructions, and Rust keeps vanilla's short cuts.
 * A subtree that does not read y is one value for the column, computed by vanilla's own {@code compute}. Anything else
 * (a mod's function, the blending at old chunk borders) is filled by its own {@code fillArray} and handed over as an
 * array; that is only the same where vanilla computes it at every point too, so elsewhere the tree is not compiled and
 * vanilla fills it. So is a tree with a nested interpolator or a per-cell cache, whose values depend on the chunk's state.
 */
public final class DensityColumn {
    /** Where a noise's program comes from: the mixins in the game, reflection in the developer check. */
    public interface Programs {
        ByteBuffer normal(NormalNoise noise);

        ByteBuffer blended(BlendedNoise noise);

        /**
         * Whether this Larion density function class is the version whose maths native/src/density.rs has (the class
         * file's SHA-256); the vector writer and the developer check answer yes for their stand-ins.
         */
        default boolean larion(Class<?> type) {
            return LarionOps.verified(type);
        }

        /** Where a program's bytes are, for the instruction that points into it. The vector writer numbers them instead. */
        default long address(ByteBuffer program) {
            return Natives.address(program);
        }
    }

    // native/src/density.rs `op`
    private static final int CONSTANT = 0, INPUT = 1, SCALAR = 2, ADD = 3, MUL = 4, MIN = 5, MAX = 6, MUL_CONSTANT = 7,
            ADD_CONSTANT = 8, ABS = 9, SQUARE = 10, CUBE = 11, HALF_NEGATIVE = 12, QUARTER_NEGATIVE = 13, SQUEEZE = 14,
            CLAMP = 15, RANGE = 16, GRADIENT = 17, NOISE = 18, SHIFTED_NOISE = 19, SHIFT = 20, BLENDED = 21, WEIRD = 22,
            SPLINE = 23, SIGNUM = 24, DIV = 25, SQRT = 26;
    private static final String[] NAMES = {"CONSTANT", "INPUT", "SCALAR", "ADD", "MUL", "MIN", "MAX", "MUL_CONSTANT",
            "ADD_CONSTANT", "ABS", "SQUARE", "CUBE", "HALF_NEGATIVE", "QUARTER_NEGATIVE", "SQUEEZE", "CLAMP", "RANGE",
            "GRADIENT", "NOISE", "SHIFTED_NOISE", "SHIFT", "BLENDED", "WEIRD", "SPLINE", "SIGNUM", "DIV", "SQRT"};
    /** longs of one instruction: op and a, b and c, p, q, noise address, noise length */
    private static final int WORDS = 6;

    private static final ThreadLocal<Buffers> BUFFERS = ThreadLocal.withInitial(Buffers::new);

    private final long[] code;
    private final DensityFunction[] scalars;
    private final DensityFunction[] inputs;
    /** the programs the instructions point into */
    private final ByteBuffer[] noises;
    /** the spline tables the instructions point into */
    private final ByteBuffer[] tables;

    private DensityColumn(Compiler compiler) {
        code = Arrays.copyOf(compiler.code, compiler.size * WORDS);
        scalars = compiler.scalars.toArray(DensityFunction[]::new);
        inputs = compiler.inputs.toArray(DensityFunction[]::new);
        noises = compiler.noises.toArray(ByteBuffer[]::new);
        tables = compiler.tables.toArray(ByteBuffer[]::new);
    }

    /**
     * The program of {@code root}, or null when vanilla has to fill it (see the class) or there is no noise to move.
     *
     * @param noBlending the chunk's blender is the empty one
     * @param changed    node classes whose maths another mod's mixin changes
     */
    public static DensityColumn compile(DensityFunction root, boolean noBlending, Programs programs,
            Predicate<Class<?>> changed) {
        return compile(root, noBlending, programs, changed, null);
    }

    /** As above; {@code why} (may be null) gets the first reason when the answer is null, for the developer check. */
    public static DensityColumn compile(DensityFunction root, boolean noBlending, Programs programs,
            Predicate<Class<?>> changed, Consumer<String> why) {
        Compiler compiler = new Compiler(noBlending, programs, changed);
        if (compiler.emit(root, true) < 0) {
            if (why != null) why.accept(compiler.reason == null ? "unknown" : compiler.reason);
            return null;
        }
        if (compiler.noises.isEmpty() && compiler.tables.isEmpty()) {
            if (why != null) why.accept("no noise or spline to move");
            return null;
        }
        return new DensityColumn(compiler);
    }

    /** The program as text, one instruction a line (the node dump of a mismatch found by {@link DensityVerify}). */
    public String dump() {
        StringBuilder text = new StringBuilder(describe()).append('\n');
        for (int i = 0; i < code.length / WORDS; i++) {
            long head = code[i * WORDS], tail = code[i * WORDS + 1];
            int op = (int) head;
            text.append(i).append(": ").append(op < NAMES.length ? NAMES[op] : "op " + op).append(" a=").append((int) (head >>> 32))
                    .append(" b=").append((int) tail).append(" c=").append((int) (tail >>> 32)).append(" p=")
                    .append(Double.longBitsToDouble(code[i * WORDS + 2])).append(" q=")
                    .append(Double.longBitsToDouble(code[i * WORDS + 3])).append(code[i * WORDS + 5] != 0 ? " data=" + code[i * WORDS + 5] + " bytes" : "")
                    .append('\n');
        }
        return text.toString();
    }

    /** Sizes of the program, for the developer check's report. */
    public String describe() {
        return code.length / WORDS + " instructions, " + scalars.length + " scalar subtrees, " + inputs.length
                + " java inputs, " + noises.length + " noise programs";
    }

    public String javaParts() {
        if (inputs.length == 0) return "";
        java.util.Set<String> names = new java.util.TreeSet<>();
        for (DensityFunction input : inputs) names.add(input.getClass().getName());
        return " " + names;
    }

    /** {@code out[i]} is the root at {@code provider.forIndex(i)}; the points must share x and z and step evenly in y. */
    public void fill(double[] out, DensityFunction.ContextProvider provider) {
        int count = out.length;
        // everything that runs Java comes first: it may fill another column on this thread
        double[][] arrays = new double[inputs.length][];
        for (int i = 0; i < inputs.length; i++) {
            arrays[i] = new double[count];
            inputs[i].fillArray(arrays[i], provider);
        }
        DensityFunction.FunctionContext first = provider.forIndex(0);
        int x = first.blockX(), y0 = first.blockY(), z = first.blockZ();
        double[] values = new double[scalars.length];
        for (int i = 0; i < scalars.length; i++) values[i] = scalars[i].compute(first);
        int step = count > 1 ? provider.forIndex(1).blockY() - y0 : 0;
        // vanilla leaves the chunk at the column's last point
        provider.forIndex(count - 1);

        Buffers buffers = BUFFERS.get();
        int instructions = code.length / WORDS;
        int head = values.length + arrays.length * count;
        buffers.size(code.length, head + count);
        buffers.longs.put(0, code);
        buffers.doubles.put(0, values);
        for (int i = 0; i < arrays.length; i++) buffers.doubles.put(values.length + i * count, arrays[i]);
        NativeStats.count(NativeStats.Kernel.DENSITY);
        int status = Natives.densityColumn(buffers.program, instructions, buffers.io, values.length, arrays.length,
                count, x, y0, step, z);
        if (status != 0) throw new IllegalStateException("the native density kernel refused " + instructions + " instructions");
        buffers.doubles.get(head, out, 0, count);
    }

    /** One thread's copies for the call. */
    private static final class Buffers {
        ByteBuffer program;
        ByteBuffer io;
        LongBuffer longs;
        DoubleBuffer doubles;

        void size(int programWords, int ioWords) {
            if (program == null || program.capacity() < programWords * 8) {
                program = direct(programWords);
                longs = program.asLongBuffer();
            }
            if (io == null || io.capacity() < ioWords * 8) {
                io = direct(ioWords);
                doubles = io.asDoubleBuffer();
            }
        }

        private static ByteBuffer direct(int words) {
            return ByteBuffer.allocateDirect(Math.max(words, 1024) * 8).order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    private static final class Compiler {
        private final boolean noBlending;
        private final Programs programs;
        private final Predicate<Class<?>> changed;
        private final Map<DensityFunction, Integer> done = new IdentityHashMap<>();
        private final Map<DensityFunction, Boolean> free = new IdentityHashMap<>();
        long[] code = new long[64 * WORDS];
        int size;
        final List<DensityFunction> scalars = new ArrayList<>();
        final List<DensityFunction> inputs = new ArrayList<>();
        final List<ByteBuffer> noises = new ArrayList<>();
        final List<ByteBuffer> tables = new ArrayList<>();
        private final Map<Object, Integer> splines = new IdentityHashMap<>();
        /** why the first node refused, for the developer check */
        String reason;

        Compiler(boolean noBlending, Programs programs, Predicate<Class<?>> changed) {
            this.noBlending = noBlending;
            this.programs = programs;
            this.changed = changed;
        }

        /**
         * The index of the node's instruction, or -1 when the tree cannot be compiled. {@code every}: vanilla computes
         * this node at every point of the column.
         */
        int emit(DensityFunction f, boolean every) {
            f = unwrap(f);
            Integer at = done.get(f);
            if (at != null) return at;
            int result = node(f, every);
            if (result >= 0) done.put(f, result);
            return result;
        }

        /** Holders and cache_once give their function's own value at every point. */
        private static DensityFunction unwrap(DensityFunction f) {
            while (true) {
                if (f.getClass() == DensityFunctions.HolderHolder.class) f = ((DensityFunctions.HolderHolder) f).function().value();
                else if (f.getClass() == NoiseChunk.CacheOnce.class) f = ((DensityFunctions.MarkerOrMarked) f).wrapped();
                else return f;
            }
        }

        private int node(DensityFunction f, boolean every) {
            Class<?> kind = f.getClass();
            if (kind == NoiseChunk.NoiseInterpolator.class || kind == NoiseChunk.CacheAllInCell.class) {
                return no("nested interpolator or per-cell cache: " + kind.getSimpleName());
            }
            if (yFree(f)) {
                if (f instanceof DensityFunctions.Constant constant) return add(CONSTANT, 0, 0, 0, constant.value(), 0);
                scalars.add(f);
                return add(SCALAR, scalars.size() - 1, 0, 0, 0, 0);
            }
            // a 2D cache over something that reads y hands out whatever it saw first
            if (kind == NoiseChunk.Cache2D.class) return no("cache_2d over a y-reading tree");
            // the beardifier answers from the position and the chunk's structure pieces alone: computed at every point
            // where vanilla would ask only some, it gives the same values (a datapack can put it under a short cut)
            if (f instanceof DensityFunctions.BeardifierOrMarker) return input(f, true);
            if (changed.test(kind)) return input(f, every);
            LarionOps.Kind larion = larion(f);
            if (larion != null) {
                // x and z read no y (y-free, so they never get here); a sine over a y-reading input stays Java
                switch (larion) {
                    case SIGNUM -> {
                        return unary(SIGNUM, emit(LarionOps.first(f), every), 0, 0);
                    }
                    case SQRT -> {
                        return unary(SQRT, emit(LarionOps.first(f), every), 0, 0);
                    }
                    case DIV -> {
                        int a = emit(LarionOps.first(f), every);
                        if (a < 0) return -1;
                        int b = emit(LarionOps.second(f), every);
                        return b < 0 ? -1 : add(DIV, a, b, 0, 0, 0);
                    }
                    default -> {
                        return input(f, every);
                    }
                }
            }
            if (kind == DensityFunctions.Ap2.class) {
                DensityFunctions.Ap2 two = (DensityFunctions.Ap2) f;
                int a = emit(two.argument1(), every);
                if (a < 0) return -1;
                return switch (two.type()) {
                    case ADD -> binary(ADD, a, emit(two.argument2(), every), 0);
                    case MUL -> binary(MUL, a, emit(two.argument2(), false), 0);
                    case MIN -> binary(MIN, a, emit(two.argument2(), false), two.argument2().minValue());
                    case MAX -> binary(MAX, a, emit(two.argument2(), false), two.argument2().maxValue());
                };
            }
            if (f instanceof DensityFunctions.MulOrAdd linear && kind == DensityFunctions.MulOrAdd.class) {
                int op = linear.specificType() == DensityFunctions.MulOrAdd.Type.MUL ? MUL_CONSTANT : ADD_CONSTANT;
                return unary(op, emit(linear.input(), every), linear.argument(), 0);
            }
            if (kind == DensityFunctions.Mapped.class) {
                DensityFunctions.Mapped mapped = (DensityFunctions.Mapped) f;
                int op = switch (mapped.type()) {
                    case ABS -> ABS;
                    case SQUARE -> SQUARE;
                    case CUBE -> CUBE;
                    case HALF_NEGATIVE -> HALF_NEGATIVE;
                    case QUARTER_NEGATIVE -> QUARTER_NEGATIVE;
                    case SQUEEZE -> SQUEEZE;
                };
                return unary(op, emit(mapped.input(), every), 0, 0);
            }
            if (f instanceof DensityFunctions.Clamp clamp) {
                return unary(CLAMP, emit(clamp.input(), every), clamp.minValue(), clamp.maxValue());
            }
            if (f instanceof DensityFunctions.RangeChoice choice) {
                int a = emit(choice.input(), every);
                if (a < 0) return -1;
                int b = emit(choice.whenInRange(), false);
                if (b < 0) return -1;
                int c = emit(choice.whenOutOfRange(), false);
                if (c < 0) return -1;
                return add(RANGE, a, b, c, choice.minInclusive(), choice.maxExclusive());
            }
            if (f instanceof DensityFunctions.YClampedGradient gradient) {
                return add(GRADIENT, gradient.fromY(), gradient.toY(), 0, gradient.fromValue(), gradient.toValue());
            }
            if (f instanceof DensityFunctions.Noise noise) {
                NormalNoise value = noise.noise().noise();
                if (value == null) return add(CONSTANT, 0, 0, 0, 0, 0);
                return noise(add(NOISE, 0, 0, 0, noise.xzScale(), noise.yScale()), programs.normal(value));
            }
            if (f instanceof DensityFunctions.ShiftedNoise shifted) {
                NormalNoise value = shifted.noise().noise();
                if (value == null) return add(CONSTANT, 0, 0, 0, 0, 0);
                int a = emit(shifted.shiftX(), false);
                if (a < 0) return -1;
                int b = emit(shifted.shiftY(), false);
                if (b < 0) return -1;
                int c = emit(shifted.shiftZ(), false);
                if (c < 0) return -1;
                return noise(add(SHIFTED_NOISE, a, b, c, shifted.xzScale(), shifted.yScale()), programs.normal(value));
            }
            if (f instanceof DensityFunctions.Shift shift) {
                NormalNoise value = shift.offsetNoise().noise();
                if (value == null) return add(CONSTANT, 0, 0, 0, 0, 0);
                return noise(add(SHIFT, 0, 0, 0, 0, 0), programs.normal(value));
            }
            if (kind == DensityFunctions.Spline.class) {
                // vanilla's spline maths is these classes' code: refuse it where another mod's mixin changes any of it
                if (changed.test(CubicSpline.Multipoint.class) || changed.test(CubicSpline.Constant.class)
                        || changed.test(DensityFunctions.Spline.Coordinate.class) || changed.test(Mth.class)) {
                    return input(f, every);
                }
                return spline(((DensityFunctions.Spline) f).spline(), every);
            }
            // a subclass may change compute: only the exact class is the vanilla maths
            if (kind == BlendedNoise.class) {
                return noise(add(BLENDED, 0, 0, 0, 0, 0), programs.blended((BlendedNoise) f));
            }
            if (f instanceof DensityFunctions.WeirdScaledSampler weird) {
                int a = emit(weird.input(), every);
                if (a < 0) return -1;
                int mapper = weird.rarityValueMapper() == DensityFunctions.WeirdScaledSampler.RarityValueMapper.TYPE1 ? 0 : 1;
                int at = add(WEIRD, a, mapper, 0, 0, 0);
                NormalNoise value = weird.noise().noise();
                return value == null ? at : noise(at, programs.normal(value));
            }
            if (f instanceof DensityFunctions.BlendDensity blend && noBlending) return emit(blend.input(), every);
            return input(f, every);
        }

        /**
         * A spline as SPLINE instructions, one per multipoint level, in vanilla's own order of evaluation: the coordinate
         * at every point where the spline is asked, a point's sub-spline only where its interval needs it ({@code every}
         * is false for those).
         */
        private int spline(CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> spline, boolean every) {
            if (spline instanceof CubicSpline.Constant<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> constant) {
                return add(CONSTANT, 0, 0, 0, constant.value(), 0);
            }
            if (!(spline instanceof CubicSpline.Multipoint<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> points)) {
                return no("spline of another kind: " + spline.getClass().getName());
            }
            Integer known = splines.get(points);
            if (known != null) return known;
            int coordinate = emit(points.coordinate().function().value(), every);
            if (coordinate < 0) return -1;
            int count = points.values().size();
            // per point: location, derivative, constant (floats), child instruction or -1
            ByteBuffer table = ByteBuffer.allocateDirect(count * 16).order(ByteOrder.LITTLE_ENDIAN);
            for (int k = 0; k < count; k++) {
                float constant = 0.0F;
                int child = -1;
                CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> value = points.values().get(k);
                if (value instanceof CubicSpline.Constant<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> c) {
                    constant = c.value();
                } else {
                    child = spline(value, false);
                    if (child < 0) return -1;
                }
                table.putFloat(k * 16, points.locations()[k]);
                table.putFloat(k * 16 + 4, points.derivatives()[k]);
                table.putFloat(k * 16 + 8, constant);
                table.putInt(k * 16 + 12, child);
            }
            int at = add(SPLINE, coordinate, count, 0, 0, 0);
            code[at * WORDS + 4] = programs.address(table);
            code[at * WORDS + 5] = table.limit();
            tables.add(table);
            splines.put(points, at);
            return at;
        }

        private int no(String why) {
            if (reason == null) reason = why;
            return -1;
        }

        private int input(DensityFunction f, boolean every) {
            if (!every) return no("java INPUT under short cut: " + f.getClass().getSimpleName());
            inputs.add(f);
            return add(INPUT, inputs.size() - 1, 0, 0, 0, 0);
        }

        private int unary(int op, int a, double p, double q) {
            return a < 0 ? -1 : add(op, a, 0, 0, p, q);
        }

        private int binary(int op, int a, int b, double p) {
            return b < 0 ? -1 : add(op, a, b, 0, p, 0);
        }

        private int add(int op, int a, int b, int c, double p, double q) {
            if ((size + 1) * WORDS > code.length) code = Arrays.copyOf(code, code.length * 2);
            int at = size * WORDS;
            code[at] = op | (long) a << 32;
            code[at + 1] = b & 0xFFFFFFFFL | (long) c << 32;
            code[at + 2] = Double.doubleToRawLongBits(p);
            code[at + 3] = Double.doubleToRawLongBits(q);
            return size++;
        }

        private int noise(int at, ByteBuffer program) {
            code[at * WORDS + 4] = programs.address(program);
            code[at * WORDS + 5] = program.limit();
            noises.add(program);
            return at;
        }

        /** Whether the node's value is the same at every y of a column. Unknown kinds read y. */
        private boolean yFree(DensityFunction f) {
            f = unwrap(f);
            Boolean known = free.get(f);
            if (known != null) return known;
            boolean result = !changed.test(f.getClass()) && readsNoY(f);
            free.put(f, result);
            return result;
        }

        /** The Larion kind of a node whose class is the verified version, else null. */
        private LarionOps.Kind larion(DensityFunction f) {
            LarionOps.Kind kind = LarionOps.kind(f.getClass());
            return kind != null && programs.larion(f.getClass()) ? kind : null;
        }

        private boolean readsNoY(DensityFunction f) {
            Class<?> kind = f.getClass();
            LarionOps.Kind larion = larion(f);
            if (larion != null) {
                return switch (larion) {
                    case X, Z -> true;
                    case SIGNUM, SQRT, SINE -> yFree(LarionOps.first(f));
                    case DIV -> yFree(LarionOps.first(f)) && yFree(LarionOps.second(f));
                };
            }
            if (f instanceof DensityFunctions.Constant || f instanceof DensityFunctions.ShiftA
                    || f instanceof DensityFunctions.ShiftB || kind == NoiseChunk.FlatCache.class
                    || kind == DensityFunctions.EndIslandDensityFunction.class || f == DensityFunctions.blendAlpha()
                    || f == DensityFunctions.blendOffset()) {
                return true;
            }
            if (kind == NoiseChunk.Cache2D.class) return yFree(((DensityFunctions.MarkerOrMarked) f).wrapped());
            if (f instanceof DensityFunctions.Noise noise) return noise.yScale() == 0.0;
            if (f instanceof DensityFunctions.ShiftedNoise shifted) {
                return shifted.yScale() == 0.0 && yFree(shifted.shiftX()) && yFree(shifted.shiftY()) && yFree(shifted.shiftZ());
            }
            if (kind == DensityFunctions.Ap2.class) {
                DensityFunctions.Ap2 two = (DensityFunctions.Ap2) f;
                return yFree(two.argument1()) && yFree(two.argument2());
            }
            if (kind == DensityFunctions.MulOrAdd.class) return yFree(((DensityFunctions.MulOrAdd) f).input());
            if (f instanceof DensityFunctions.Mapped mapped) return yFree(mapped.input());
            if (f instanceof DensityFunctions.Clamp clamp) return yFree(clamp.input());
            if (f instanceof DensityFunctions.RangeChoice choice) {
                return yFree(choice.input()) && yFree(choice.whenInRange()) && yFree(choice.whenOutOfRange());
            }
            return f instanceof DensityFunctions.Spline spline && splineFree(spline.spline());
        }

        private boolean splineFree(CubicSpline<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> spline) {
            if (spline instanceof CubicSpline.Constant<?, ?>) return true;
            if (!(spline instanceof CubicSpline.Multipoint<DensityFunctions.Spline.Point, DensityFunctions.Spline.Coordinate> points)) {
                return false;
            }
            if (!yFree(points.coordinate().function().value())) return false;
            for (var value : points.values()) {
                if (!splineFree(value)) return false;
            }
            return true;
        }
    }
}
