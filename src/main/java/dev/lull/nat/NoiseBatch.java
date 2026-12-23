package dev.lull.nat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fills a density array from one noise with a single native call: the context provider is walked once to record
 * every point, then the kernel computes them all. The values are vanilla's, bit for bit (the developer check
 * {@code gradlew nativeExact} proves it). Every array size goes through the kernel, and so does a call made while
 * another fill of the same thread is running (a pool of recorders per thread): nothing is refused and nothing falls
 * back. The buffers are the recorder's own and sized here, so the native call does no checking of its own work.
 */
public final class NoiseBatch {
    private static final ThreadLocal<Recorders> RECORDERS = ThreadLocal.withInitial(Recorders::new);

    private NoiseBatch() {}

    /** {@code BlendedNoise}: {@code program} from {@link NoisePrograms#blended}. */
    public static void blended(ByteBuffer program, DensityFunction.ContextProvider provider, double[] out) {
        fill(program, true, provider, out, 1.0, 1.0, null, null, null);
    }

    /** {@code Noise} and {@code ShiftedNoise}: {@code program} from {@link NoisePrograms#normal}. */
    public static void normal(ByteBuffer program, DensityFunction.ContextProvider provider, double[] out,
            double xzScale, double yScale, DensityFunction shiftX, DensityFunction shiftY, DensityFunction shiftZ) {
        fill(program, false, provider, out, xzScale, yScale, shiftX, shiftY, shiftZ);
    }

    private static void fill(ByteBuffer program, boolean blended, DensityFunction.ContextProvider provider,
            double[] out, double xzScale, double yScale, DensityFunction shiftX, DensityFunction shiftY,
            DensityFunction shiftZ) {
        int count = out.length;
        if (count == 0) return;
        Recorders recorders = RECORDERS.get();
        Points points = recorders.take();
        try {
            points.start(count, xzScale, yScale, shiftX, shiftY, shiftZ);
            // the provider writes each point's call number where its value belongs, whatever order it uses
            provider.fillAllDirectly(out, points);
            if (points.taken != count) {
                throw new IllegalStateException("a context provider visited " + points.taken + " of " + count + " points");
            }
            NativeStats.count(NativeStats.Kernel.NOISE);
            int status = blended
                    ? Natives.noiseBlended(program, points.io, count)
                    : Natives.noiseNormal(program, points.io, count);
            if (status != 0) throw new IllegalStateException("the native noise kernel refused " + count + " points");
            DoubleBuffer values = points.values;
            int results = 3 * count;
            for (int i = 0; i < count; i++) out[i] = values.get(results + (int) out[i]);
        } finally {
            // a worker thread keeps its recorders: do not keep the world the shift functions came from
            points.shiftX = null;
            points.shiftY = null;
            points.shiftZ = null;
            recorders.give();
        }
    }

    /** One thread's recorders, one per fill running at once. */
    private static final class Recorders {
        private Points[] stack = new Points[2];
        private int depth;

        Points take() {
            if (depth == stack.length) stack = java.util.Arrays.copyOf(stack, depth * 2);
            Points points = stack[depth];
            if (points == null) points = stack[depth] = new Points();
            depth++;
            return points;
        }

        void give() {
            depth--;
        }
    }

    /** One fill's point arrays (x, y, z, result) and the function that records them. */
    private static final class Points implements DensityFunction.SimpleFunction {
        ByteBuffer io;
        DoubleBuffer values;
        int count;
        int taken;
        private double xzScale;
        private double yScale;
        DensityFunction shiftX;
        DensityFunction shiftY;
        DensityFunction shiftZ;

        void start(int count, double xzScale, double yScale, DensityFunction shiftX, DensityFunction shiftY,
                DensityFunction shiftZ) {
            if (io == null || io.capacity() < count * 32) {
                io = ByteBuffer.allocateDirect(Math.max(count, 256) * 32).order(ByteOrder.LITTLE_ENDIAN);
                values = io.asDoubleBuffer();
            }
            this.count = count;
            this.taken = 0;
            this.xzScale = xzScale;
            this.yScale = yScale;
            this.shiftX = shiftX;
            this.shiftY = shiftY;
            this.shiftZ = shiftZ;
        }

        @Override
        public double compute(DensityFunction.FunctionContext context) {
            int i = taken++;
            double x = context.blockX() * xzScale;
            double y = context.blockY() * yScale;
            double z = context.blockZ() * xzScale;
            if (shiftX != null) {
                x += shiftX.compute(context);
                y += shiftY.compute(context);
                z += shiftZ.compute(context);
            }
            // a provider that visits more points than the array holds is caught by the count after the walk
            if (i < count) {
                values.put(i, x);
                values.put(count + i, y);
                values.put(2 * count + i, z);
            }
            return i;
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return Integer.MAX_VALUE;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException("the point recorder is never serialized");
        }
    }
}
