package dev.lull.unit;

import dev.lull.nat.NativeLoader;
import dev.lull.nat.NoiseBatch;
import dev.lull.nat.NoisePrograms;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

/** The batched noise kernels against vanilla's own values, bit for bit, through the same path the game takes. */
public final class NoiseKernelChecks {
    /** Around the kernel's blocks of four, and one large array. */
    private static final int[] COUNTS = {8, 9, 10, 11, 4096};
    private static final double XZ_SCALE = 0.25;
    private static final double Y_SCALE = 0.125;

    private NoiseKernelChecks() {}

    public static void run() {
        if (!NativeLoader.available()) {
            System.out.println("noise checks: no library loaded, the kernels were not checked");
            return;
        }
        SharedConstants.tryDetectVersion();
        // DensityFunction's codecs read the built-in registries
        bootstrap();
        normal(NormalNoise.create(new XoroshiroRandomSource(1), -7, 1.0, 1.0));
        // silent octaves, a zero amplitude between levels
        normal(NormalNoise.create(new XoroshiroRandomSource(2), -9, 1.0, 0.0, 1.0, 0.0, 0.5));
        blended(BlendedNoise.createUnseeded(1.0, 1.0, 80.0, 160.0, 8.0).withNewRandom(new XoroshiroRandomSource(3)));
        blended(BlendedNoise.createUnseeded(2.0, 1.0, 80.0, 60.0, 1.0).withNewRandom(new XoroshiroRandomSource(4)));
    }

    /** Forge's network class cannot start in a plain JVM; vanilla's registries are filled before it is reached. */
    private static void bootstrap() {
        try {
            Bootstrap.bootStrap();
        } catch (ExceptionInInitializerError | NoClassDefFoundError e) {
            // the registries are bootstrapped already: only Forge's channel setup failed
        }
    }

    private static void normal(NormalNoise noise) {
        ByteBuffer program = NoisePrograms.normal(perlin((PerlinNoise) get(noise, "first")),
                perlin((PerlinNoise) get(noise, "second")), (double) get(noise, "valueFactor"));
        DensityFunction plain = function(context -> noise.getValue(context.blockX() * XZ_SCALE,
                context.blockY() * Y_SCALE, context.blockZ() * XZ_SCALE));
        compare("normal noise", plain,
                (provider, out) -> {
                    NoiseBatch.normal(program, provider, out, XZ_SCALE, Y_SCALE, null, null, null);
                    return true;
                });

        DensityFunction shiftX = function(context -> context.blockZ() * 0.3);
        DensityFunction shiftY = function(context -> context.blockX() * -0.7);
        DensityFunction shiftZ = function(context -> context.blockY() * 1.1);
        DensityFunction shifted = function(context -> noise.getValue(
                context.blockX() * XZ_SCALE + shiftX.compute(context),
                context.blockY() * Y_SCALE + shiftY.compute(context),
                context.blockZ() * XZ_SCALE + shiftZ.compute(context)));
        compare("shifted noise", shifted,
                (provider, out) -> {
                    NoiseBatch.normal(program, provider, out, XZ_SCALE, Y_SCALE, shiftX, shiftY, shiftZ);
                    return true;
                });
    }

    private static void blended(BlendedNoise noise) {
        NoisePrograms.BlendedFactors factors = new NoisePrograms.BlendedFactors((double) get(noise, "xzMultiplier"),
                (double) get(noise, "yMultiplier"), (double) get(noise, "xzFactor"), (double) get(noise, "yFactor"),
                (double) get(noise, "smearScaleMultiplier"));
        ByteBuffer program = NoisePrograms.blended(factors, numbered((PerlinNoise) get(noise, "mainNoise"), 8),
                numbered((PerlinNoise) get(noise, "minLimitNoise"), 16),
                numbered((PerlinNoise) get(noise, "maxLimitNoise"), 16));
        compare("blended noise", noise, (provider, out) -> {
            NoiseBatch.blended(program, provider, out);
            return true;
        });
    }

    /** Vanilla's loop against the kernel on the same points, best of several timed rounds, call cost included. */
    public static void bench() {
        if (!NativeLoader.available()) return;
        SharedConstants.tryDetectVersion();
        bootstrap();
        NormalNoise normal = NormalNoise.create(new XoroshiroRandomSource(1), -7, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0);
        ByteBuffer normalProgram = NoisePrograms.normal(perlin((PerlinNoise) get(normal, "first")),
                perlin((PerlinNoise) get(normal, "second")), (double) get(normal, "valueFactor"));
        DensityFunction plain = function(context -> normal.getValue(context.blockX() * XZ_SCALE,
                context.blockY() * Y_SCALE, context.blockZ() * XZ_SCALE));
        BlendedNoise blended = BlendedNoise.createUnseeded(0.25, 0.125, 80.0, 160.0, 8.0)
                .withNewRandom(new XoroshiroRandomSource(3));
        NoisePrograms.BlendedFactors factors = new NoisePrograms.BlendedFactors((double) get(blended, "xzMultiplier"),
                (double) get(blended, "yMultiplier"), (double) get(blended, "xzFactor"), (double) get(blended, "yFactor"),
                (double) get(blended, "smearScaleMultiplier"));
        ByteBuffer blendedProgram = NoisePrograms.blended(factors, numbered((PerlinNoise) get(blended, "mainNoise"), 8),
                numbered((PerlinNoise) get(blended, "minLimitNoise"), 16),
                numbered((PerlinNoise) get(blended, "maxLimitNoise"), 16));
        for (int count : new int[] {64, 4096}) {
            Points points = new Points(count, new Random(count));
            double[] out = new double[count];
            time("normal noise", count, () -> points.fillAllDirectly(out, plain),
                    () -> NoiseBatch.normal(normalProgram, points, out, XZ_SCALE, Y_SCALE, null, null, null));
            time("blended noise", count, () -> points.fillAllDirectly(out, blended),
                    () -> NoiseBatch.blended(blendedProgram, points, out));
        }
    }

    private static void time(String what, int count, Runnable vanilla, Runnable kernel) {
        long best = Long.MAX_VALUE, bestKernel = Long.MAX_VALUE;
        int rounds = Math.max(20, 400_000 / count);
        for (int attempt = 0; attempt < 12; attempt++) {
            long a = System.nanoTime();
            for (int i = 0; i < rounds; i++) vanilla.run();
            best = Math.min(best, System.nanoTime() - a);
            a = System.nanoTime();
            for (int i = 0; i < rounds; i++) kernel.run();
            bestKernel = Math.min(bestKernel, System.nanoTime() - a);
        }
        System.out.printf("%s, %d points: vanilla %.1f ns/point, kernel %.1f ns/point, %.2fx%n", what, count,
                best / (double) rounds / count, bestKernel / (double) rounds / count, (double) best / bestKernel);
    }

    private interface Batch {
        boolean fill(DensityFunction.ContextProvider provider, double[] out);
    }

    private static void compare(String what, DensityFunction vanilla, Batch batch) {
        for (int count : COUNTS) {
            Points points = new Points(count, new Random(count));
            double[] out = new double[count];
            check(batch.fill(points, out), what + ": the kernel refused " + count + " points");
            for (int i = 0; i < count; i++) {
                double expected = vanilla.compute(points.forIndex(i));
                check(Double.doubleToLongBits(out[i]) == Double.doubleToLongBits(expected),
                        what + " at point " + i + " of " + count + ": " + out[i] + ", vanilla " + expected);
            }
        }
    }

    /** Random block positions out to the world border, visited last to first to check where results land. */
    private static final class Points implements DensityFunction.ContextProvider {
        private final DensityFunction.FunctionContext[] contexts;

        Points(int count, Random random) {
            contexts = new DensityFunction.FunctionContext[count];
            for (int i = 0; i < count; i++) {
                int reach = i % 4 == 0 ? 30_000_000 : 2_000;
                contexts[i] = new DensityFunction.SinglePointContext(random.nextInt(-reach, reach),
                        random.nextInt(-64, 320), random.nextInt(-reach, reach));
            }
        }

        @Override
        public DensityFunction.FunctionContext forIndex(int index) {
            return contexts[index];
        }

        @Override
        public void fillAllDirectly(double[] out, DensityFunction function) {
            for (int i = contexts.length - 1; i >= 0; i--) out[i] = function.compute(contexts[i]);
        }
    }

    private interface Value {
        double at(DensityFunction.FunctionContext context);
    }

    private static DensityFunction function(Value value) {
        return new DensityFunction.SimpleFunction() {
            @Override
            public double compute(DensityFunction.FunctionContext context) {
                return value.at(context);
            }

            @Override
            public double minValue() {
                return -Double.MAX_VALUE;
            }

            @Override
            public double maxValue() {
                return Double.MAX_VALUE;
            }

            @Override
            public KeyDispatchDataCodec<? extends DensityFunction> codec() {
                throw new UnsupportedOperationException("a check function is never serialized");
            }
        };
    }

    private static NoisePrograms.Perlin perlin(PerlinNoise noise) {
        ImprovedNoise[] levels = (ImprovedNoise[]) get(noise, "noiseLevels");
        it.unimi.dsi.fastutil.doubles.DoubleList list =
                (it.unimi.dsi.fastutil.doubles.DoubleList) get(noise, "amplitudes");
        NoisePrograms.Octave[] octaves = new NoisePrograms.Octave[levels.length];
        double[] amplitudes = new double[levels.length];
        for (int i = 0; i < levels.length; i++) {
            octaves[i] = octave(levels[i]);
            amplitudes[i] = list.getDouble(i);
        }
        return new NoisePrograms.Perlin(octaves, amplitudes, (double) get(noise, "lowestFreqInputFactor"),
                (double) get(noise, "lowestFreqValueFactor"));
    }

    private static NoisePrograms.Octave[] numbered(PerlinNoise noise, int count) {
        NoisePrograms.Octave[] octaves = new NoisePrograms.Octave[count];
        for (int i = 0; i < count; i++) octaves[i] = octave(noise.getOctaveNoise(i));
        return octaves;
    }

    private static NoisePrograms.Octave octave(ImprovedNoise noise) {
        if (noise == null) return null;
        return new NoisePrograms.Octave(noise.xo, noise.yo, noise.zo, (byte[]) get(noise, "p"));
    }

    private static Object get(Object owner, String name) {
        try {
            Field field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(name + " of " + owner.getClass().getName(), e);
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
