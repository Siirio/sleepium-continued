package dev.lull.nat;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import me.jellysquid.mods.sodium.client.render.chunk.occlusion.GridWalkRef;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

/**
 * Developer check, never shipped: the Rust kernels against vanilla's own classes and Embium's Java section walk, bit for
 * bit, on large random and boundary inputs. The Java side here is the reference that proves the results; the game has no
 * copy of it. Run: {@code gradlew nativeExact} (all checks), {@code gradlew nativeExact -PwriteVectors} (rewrites
 * native/selftest/vectors.bin, then rebuild). Exit code 1 on any difference.
 *
 * <p>NaN results count as equal when both are NaN: the Java language does not fix a NaN's payload.
 */
public final class NativeExactness {
    private static final ByteOrder LE = ByteOrder.LITTLE_ENDIAN;
    private static long compared;
    private static long nanBoth;
    private static final List<String> FAILURES = new ArrayList<>();

    private NativeExactness() {}

    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        try {
            net.minecraft.server.Bootstrap.bootStrap();
        } catch (ExceptionInInitializerError | NoClassDefFoundError e) {
            // Forge's network channel cannot start in a plain JVM; vanilla's registries are filled before it is reached
        }
        Path vectors = Path.of(System.getProperty("sleepium.vectors", "native/selftest/vectors.bin"));
        byte[] generated = vectors();
        if (args.length > 0 && args[0].equals("write")) {
            Files.write(vectors, generated);
            System.out.println("wrote " + vectors + " (" + generated.length + " bytes); rebuild the library now");
            return;
        }
        if (!NativeLoader.available()) {
            System.out.println("FAIL the library is not usable: " + NativeLoader.failure());
            System.exit(1);
        }
        if (!Arrays.equals(Files.readAllBytes(vectors), generated)) fail("native/selftest/vectors.bin is not what vanilla and Embium give now (run nativeExact -PwriteVectors, rebuild)");
        long start = System.nanoTime();
        long seed = Long.getLong("exact.seed", 20261219L);
        normal(new SplittableRandom(seed), Integer.getInteger("exact.noises", 40));
        blended(new SplittableRandom(seed + 1), Integer.getInteger("exact.blends", 16));
        walks(new SplittableRandom(seed + 2), Integer.getInteger("exact.walks", 400));
        zlib(new SplittableRandom(seed + 3));
        zstd();
        ShadowExact.frustum(new SplittableRandom(seed + 7),
                new java.io.File("libs/compat/emberlens-mc1.20.1-1.8.12.jar"), NativeExactness::fail);
        DensityExact.check(new SplittableRandom(seed + 4), (what, pair) -> compare(what, pair[0], pair[1]), NativeExactness::fail);
        VerifyExact.check(NativeExactness::fail);
        LarionExact.check(new SplittableRandom(seed + 6), (what, pair) -> compare(what, pair[0], pair[1]), NativeExactness::fail);
        String packs = System.getProperty("exact.datapack");
        if (packs != null) {
            for (String jar : packs.split("[;|]")) {
                if (new java.io.File(jar).getName().startsWith("larionforgeport")) {
                    LarionExact.hashes(new java.io.File(jar), NativeExactness::fail);
                    break;
                }
            }
        }
        SplineExact.check(new SplittableRandom(seed + 5), (what, pair) -> compare(what, pair[0], pair[1]), NativeExactness::fail);
        BlendExact.main(new String[0]);
        System.out.printf("compared %,d values and queues, %,d NaN pairs, %d failures, %.1f s%n", compared, nanBoth,
                FAILURES.size(), (System.nanoTime() - start) / 1e9);
        FAILURES.stream().limit(30).forEach(f -> System.out.println("FAIL " + f));
        System.exit(FAILURES.isEmpty() ? 0 : 1);
    }

    private static void fail(String what) {
        FAILURES.add(what);
    }

    // ------------------------------------------------------------------------------------------------ noise

    private static NormalNoise randomNormal(SplittableRandom r, boolean many) {
        int octaves = many ? 70 + r.nextInt(30) : 1 + r.nextInt(12);
        double[] amplitudes = new double[octaves];
        for (int i = 0; i < octaves; i++) amplitudes[i] = r.nextInt(4) == 0 ? 0.0 : r.nextDouble(-2.0, 2.0);
        amplitudes[r.nextInt(octaves)] = 1.0;
        int first = -(many ? 3 : 1 + r.nextInt(15)) - r.nextInt(3);
        return NormalNoise.create(new XoroshiroRandomSource(r.nextLong()), first, amplitudes);
    }

    /** Coordinates: ordinary, integral, at wrap and floor boundaries, and the values a double can hold at its edges. */
    private static double coordinate(SplittableRandom r) {
        return switch (r.nextInt(14)) {
            case 0 -> r.nextInt(-64, 64);
            case 1 -> r.nextInt(-30_000_000, 30_000_000);
            case 2 -> r.nextDouble(-2000, 2000);
            case 3 -> r.nextDouble(-3.0E7, 3.0E7);
            case 4 -> (r.nextInt(5) - 2) * 3.3554432E7 + r.nextInt(-2, 3) * 0.5;
            case 5 -> Math.nextUp((double) r.nextInt(-100, 100));
            case 6 -> Math.nextDown((double) r.nextInt(-100, 100));
            case 7 -> new double[] {0.0, -0.0, 0.5, -0.5, 1.0E-300, -1.0E-300, Double.MIN_VALUE}[r.nextInt(7)];
            case 8 -> new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                    Double.MAX_VALUE, -Double.MAX_VALUE}[r.nextInt(5)];
            case 9 -> r.nextBoolean() ? 2147483647.0 + r.nextInt(-2, 3) : -2147483648.0 + r.nextInt(-2, 3);
            case 10 -> (r.nextBoolean() ? 1 : -1) * Math.pow(2, r.nextInt(0, 70)) + r.nextInt(-1, 2);
            case 11 -> Double.longBitsToDouble(r.nextLong());
            case 12 -> r.nextDouble(-1.0E10, 1.0E10);
            default -> r.nextInt(-1_000_000, 1_000_000) / 16.0;
        };
    }

    private static final int[] COUNTS = {1, 2, 3, 4, 5, 6, 7, 8, 9, 15, 16, 17, 31, 49, 50, 128, 1000, 4099};

    private static void normal(SplittableRandom r, int noises) {
        for (int n = 0; n < noises; n++) {
            NormalNoise noise = randomNormal(r, n % 10 == 9);
            ByteBuffer program = programNormal(noise);
            for (int count : COUNTS) {
                double[][] points = new double[3][count];
                for (int i = 0; i < count; i++) for (int a = 0; a < 3; a++) points[a][i] = coordinate(r);
                double[] expected = new double[count];
                for (int i = 0; i < count; i++) expected[i] = noise.getValue(points[0][i], points[1][i], points[2][i]);
                compare("normal noise " + n + " x" + count, expected, runNormal(program, points, count));
            }
        }
    }

    private static void blended(SplittableRandom r, int blends) {
        for (int n = 0; n < blends; n++) {
            double xz = n == 0 ? 0.25 : r.nextDouble(0.05, 4), y = n == 0 ? 0.125 : r.nextDouble(0.05, 4);
            double xzf = n == 0 ? 80 : r.nextDouble(20, 200), yf = n == 0 ? 160 : r.nextDouble(20, 400);
            double smear = n == 0 ? 8 : r.nextDouble(0.5, 16);
            BlendedNoise noise = BlendedNoise.createUnseeded(xz, y, xzf, yf, smear)
                    .withNewRandom(new XoroshiroRandomSource(r.nextLong()));
            ByteBuffer program = programBlended(noise);
            for (int count : COUNTS) {
                double[][] points = new double[3][count];
                for (int i = 0; i < count; i++) {
                    points[0][i] = blockCoordinate(r);
                    points[1][i] = r.nextInt(5) == 0 ? r.nextInt(-2048, 2048) : r.nextInt(-64, 320);
                    points[2][i] = blockCoordinate(r);
                }
                double[] expected = new double[count];
                for (int i = 0; i < count; i++) {
                    expected[i] = noise.compute(new DensityFunction.SinglePointContext((int) points[0][i],
                            (int) points[1][i], (int) points[2][i]));
                }
                compare("blended noise " + n + " x" + count, expected, runBlended(program, points, count));
            }
        }
    }

    private static int blockCoordinate(SplittableRandom r) {
        return switch (r.nextInt(6)) {
            case 0 -> r.nextInt(-64, 64);
            case 1 -> r.nextInt(-30_000_000, 30_000_000);
            case 2 -> new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE, 0, -1, 1}[r.nextInt(5)];
            case 3 -> (int) (r.nextInt(-2, 3) * 3.3554432E7 * 0.0625 * 16) + r.nextInt(-2, 3);
            default -> r.nextInt(-5000, 5000);
        };
    }

    private static double[] runNormal(ByteBuffer program, double[][] points, int count) {
        ByteBuffer io = io(points, count);
        int status = Natives.noiseNormal(program, io, count);
        if (status != 0) fail("normal kernel status " + status);
        return results(io, count);
    }

    private static double[] runBlended(ByteBuffer program, double[][] points, int count) {
        ByteBuffer io = io(points, count);
        int status = Natives.noiseBlended(program, io, count);
        if (status != 0) fail("blended kernel status " + status);
        return results(io, count);
    }

    private static ByteBuffer io(double[][] points, int count) {
        ByteBuffer io = ByteBuffer.allocateDirect(count * 32).order(LE);
        for (int a = 0; a < 3; a++) for (int i = 0; i < count; i++) io.putDouble((a * count + i) * 8, points[a][i]);
        return io;
    }

    private static double[] results(ByteBuffer io, int count) {
        double[] out = new double[count];
        for (int i = 0; i < count; i++) out[i] = io.getDouble((3 * count + i) * 8);
        return out;
    }

    private static void compare(String what, double[] expected, double[] actual) {
        for (int i = 0; i < expected.length; i++) {
            compared++;
            boolean same = Double.doubleToRawLongBits(expected[i]) == Double.doubleToRawLongBits(actual[i]);
            if (!same && Double.isNaN(expected[i]) && Double.isNaN(actual[i])) {
                nanBoth++;
                continue;
            }
            if (!same) {
                fail(what + " point " + i + ": rust " + actual[i] + " (" + Long.toHexString(Double.doubleToRawLongBits(actual[i]))
                        + "), vanilla " + expected[i] + " (" + Long.toHexString(Double.doubleToRawLongBits(expected[i])) + ")");
                return;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ programs

    static ByteBuffer programNormal(NormalNoise noise) {
        return NoisePrograms.normal(perlin((PerlinNoise) get(noise, "first")), perlin((PerlinNoise) get(noise, "second")),
                (double) get(noise, "valueFactor"));
    }

    static ByteBuffer programBlended(BlendedNoise noise) {
        NoisePrograms.BlendedFactors factors = new NoisePrograms.BlendedFactors((double) get(noise, "xzMultiplier"),
                (double) get(noise, "yMultiplier"), (double) get(noise, "xzFactor"), (double) get(noise, "yFactor"),
                (double) get(noise, "smearScaleMultiplier"));
        return NoisePrograms.blended(factors, numbered((PerlinNoise) get(noise, "mainNoise"), 8),
                numbered((PerlinNoise) get(noise, "minLimitNoise"), 16), numbered((PerlinNoise) get(noise, "maxLimitNoise"), 16));
    }

    private static NoisePrograms.Perlin perlin(PerlinNoise noise) {
        ImprovedNoise[] levels = (ImprovedNoise[]) get(noise, "noiseLevels");
        it.unimi.dsi.fastutil.doubles.DoubleList list = (it.unimi.dsi.fastutil.doubles.DoubleList) get(noise, "amplitudes");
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

    // ------------------------------------------------------------------------------------------------ section walk

    /** A grid and a frame as Embium's SectionGrid lays them out: the buffers, identical for the two walks. */
    private record Grid(ByteBuffer frame, ByteBuffer cells, int cellCount) {
        Grid copy() {
            return new Grid(copyOf(frame), copyOf(cells), cellCount);
        }
    }

    private static ByteBuffer copyOf(ByteBuffer source) {
        ByteBuffer copy = ByteBuffer.allocateDirect(source.capacity()).order(LE);
        copy.put(0, source, 0, source.capacity());
        return copy;
    }

    private static Grid grid(SplittableRandom r, int bits, int ySections) {
        int side = 1 << bits;
        int count = ySections << (2 * bits);
        ByteBuffer cells = ByteBuffer.allocateDirect(count * GridWalkRef.CELL_BYTES).order(LE);
        ByteBuffer frame = ByteBuffer.allocateDirect(GridWalkRef.FRAME_BYTES).order(LE);
        int minY = r.nextInt(-8, 8);
        int originX = r.nextInt(-2000, 2000), originZ = r.nextInt(-2000, 2000);
        int originY = r.nextInt(ySections);
        int windowX = originX - side / 2, windowZ = originZ - side / 2;
        int stamp = r.nextInt(2, 1_000_000);
        int density = r.nextInt(4);
        for (int cell = 0; cell < count; cell++) {
            int ix = cell & (side - 1), iz = (cell >> bits) & (side - 1), iy = cell >> (2 * bits);
            int at = cell * GridWalkRef.CELL_BYTES;
            long visibility = switch (density) {
                case 0 -> r.nextLong();
                case 1 -> r.nextLong() & r.nextLong() & r.nextLong();
                case 2 -> -1L;
                default -> r.nextInt(8) == 0 ? 0L : r.nextLong() | r.nextLong();
            };
            cells.putLong(at + GridWalkRef.VISIBILITY_AT, visibility);
            cells.putInt(at + GridWalkRef.X_AT, windowX + Math.floorMod(ix - windowX, side));
            cells.putInt(at + GridWalkRef.Z_AT, windowZ + Math.floorMod(iz - windowZ, side));
            cells.putInt(at + GridWalkRef.STAMP_AT, r.nextInt(stamp));
            cells.put(at + GridWalkRef.INCOMING_AT, (byte) r.nextInt(64));
            int adjacency = 0b111100;
            if (iy > 0) adjacency |= 1 << 0;
            if (iy < ySections - 1) adjacency |= 1 << 1;
            // the section's neighbours are sometimes missing
            if (r.nextInt(8) == 0) adjacency &= r.nextInt(64);
            cells.put(at + GridWalkRef.ADJACENCY_AT, (byte) adjacency);
        }
        double cameraX = originX * 16.0 + r.nextDouble(16), cameraY = (minY + originY) * 16.0 + r.nextDouble(16);
        double cameraZ = originZ * 16.0 + r.nextDouble(16);
        int flags = r.nextInt(4);
        int start = (originY << (2 * bits)) | (Math.floorMod(originZ, side) << bits) | Math.floorMod(originX, side);
        frame.putInt(GridWalkRef.START_AT, start).putInt(GridWalkRef.STAMP_NUMBER_AT, stamp)
                .putInt(GridWalkRef.FLAGS_AT, flags).putInt(GridWalkRef.BITS_AT, bits).putInt(GridWalkRef.MIN_Y_AT, minY)
                .putInt(GridWalkRef.ORIGIN_AT, originX).putInt(GridWalkRef.ORIGIN_AT + 4, minY + originY)
                .putInt(GridWalkRef.ORIGIN_AT + 8, originZ);
        double[] camera = {cameraX, cameraY, cameraZ};
        for (int a = 0; a < 3; a++) {
            int whole = (int) Math.floor(camera[a]);
            frame.putInt(GridWalkRef.CAMERA_INT_AT + 4 * a, whole);
            frame.putFloat(GridWalkRef.CAMERA_FRAC_AT + 4 * a, (float) (camera[a] - whole));
            frame.putDouble(GridWalkRef.CAMERA_AT + 8 * a, camera[a]);
        }
        frame.putFloat(GridWalkRef.DISTANCE_AT, (float) (r.nextDouble(0.3, 1.0) * side * 8 + r.nextInt(3) * 16));
        float[] planes = planes(r);
        for (int i = 0; i < 24; i++) frame.putFloat(GridWalkRef.PLANES_AT + 4 * i, planes[i]);
        return new Grid(frame, cells, count);
    }

    /** Six planes a, b, c, d: a perspective frustum looking along a random direction, or (1 in 5) anything. */
    private static float[] planes(SplittableRandom r) {
        float[] out = new float[24];
        if (r.nextInt(5) == 0) {
            for (int i = 0; i < 24; i++) out[i] = (float) (i % 4 == 3 ? r.nextDouble(-200, 200) : r.nextDouble(-1, 1));
            if (r.nextInt(4) == 0) out[r.nextInt(24)] = r.nextBoolean() ? Float.NaN : -0.0f;
            return out;
        }
        double yaw = r.nextDouble(Math.PI * 2), pitch = r.nextDouble(-1.5, 1.5);
        double[] dir = {Math.cos(pitch) * Math.cos(yaw), Math.sin(pitch), Math.cos(pitch) * Math.sin(yaw)};
        double[] right = normalize(cross(dir, new double[] {0, 1, 0}));
        double[] up = cross(right, dir);
        double hx = r.nextDouble(0.3, 1.8), hy = r.nextDouble(0.3, 1.2), far = r.nextDouble(100, 1500);
        double[][] normals = {add(scale(right, Math.cos(hx)), scale(dir, Math.sin(hx))),
                add(scale(right, -Math.cos(hx)), scale(dir, Math.sin(hx))),
                add(scale(up, -Math.cos(hy)), scale(dir, Math.sin(hy))),
                add(scale(up, Math.cos(hy)), scale(dir, Math.sin(hy))), dir, scale(dir, -1)};
        double[] d = {0, 0, 0, 0, -0.05, far};
        for (int p = 0; p < 6; p++) {
            out[4 * p] = (float) normals[p][0];
            out[4 * p + 1] = (float) normals[p][1];
            out[4 * p + 2] = (float) normals[p][2];
            out[4 * p + 3] = (float) d[p];
        }
        return out;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] normalize(double[] v) {
        double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return scale(v, 1 / length);
    }

    private static double[] scale(double[] v, double s) {
        return new double[] {v[0] * s, v[1] * s, v[2] * s};
    }

    private static double[] add(double[] a, double[] b) {
        return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    /** Walks one copy in Java and one in Rust; the queue and every cell afterwards must be equal. */
    private static boolean walkEqual(Grid grid, String what) {
        Grid java = grid.copy(), rust = grid.copy();
        ByteBuffer javaQueue = ByteBuffer.allocateDirect(grid.cellCount * 4).order(LE);
        ByteBuffer rustQueue = ByteBuffer.allocateDirect(grid.cellCount * 4).order(LE);
        int expected = GridWalkRef.walk(java.frame, java.cells, javaQueue);
        int actual = SectionWalk.walk(rust.frame, rust.cells, rustQueue);
        compared++;
        if (expected != actual) {
            fail(what + ": queue length rust " + actual + ", java " + expected);
            return false;
        }
        for (int i = 0; i < expected; i++) {
            if (javaQueue.getInt(4 * i) != rustQueue.getInt(4 * i)) {
                fail(what + ": queue entry " + i + " rust " + rustQueue.getInt(4 * i) + ", java " + javaQueue.getInt(4 * i));
                return false;
            }
        }
        if (!java.cells.equals(rust.cells)) {
            fail(what + ": the cells differ after the walk (stamps or incoming directions)");
            return false;
        }
        if (!java.frame.equals(rust.frame)) {
            fail(what + ": the frame changed");
            return false;
        }
        return true;
    }

    private static void walks(SplittableRandom r, int walks) {
        long entries = 0;
        for (int w = 0; w < walks; w++) {
            int bits = 1 + w % 6;
            int ySections = 1 + r.nextInt(w % 6 == 5 ? 12 : 26);
            Grid grid = grid(r, bits, ySections);
            if (walkEqual(grid, "walk " + w + " (bits " + bits + ", " + ySections + " layers)")) entries++;
        }
        System.out.println("section walks equal: " + entries + " of " + walks);
        long shadows = 0;
        for (int w = 0; w < walks * 4; w++) {
            int bits = 1 + w % 6;
            int ySections = 1 + r.nextInt(w % 6 == 5 ? 12 : 26);
            Grid grid = grid(r, bits, ySections);
            ShadowExact.shape(r, grid.frame());
            if (walkEqual(grid, "shadow walk " + w + " (bits " + bits + ", " + ySections + " layers)")) shadows++;
        }
        System.out.println("shadow walks equal: " + shadows + " of " + walks * 4);
    }

    // ------------------------------------------------------------------------------------------------ zlib

    /** The JDK inflates what Rust deflates and Rust inflates what the JDK deflates, to the same bytes. */
    private static void zlib(SplittableRandom r) throws Exception {
        int streams = 0;
        for (int round = 0; round < 600; round++) {
            byte[] data = new byte[round % 50 == 0 ? r.nextInt(1 << 22) : r.nextInt(1 << (round % 17))];
            int alphabet = 1 + r.nextInt(256);
            for (int i = 0; i < data.length; i++) data[i] = (byte) r.nextInt(alphabet);
            java.io.ByteArrayOutputStream ours = new java.io.ByteArrayOutputStream(), theirs = new java.io.ByteArrayOutputStream();
            try (var out = Zlib.deflating(ours)) {
                out.write(data);
            }
            try (var out = new java.util.zip.DeflaterOutputStream(theirs)) {
                out.write(data);
            }
            if (!Arrays.equals(data, new java.util.zip.InflaterInputStream(
                    new java.io.ByteArrayInputStream(ours.toByteArray())).readAllBytes())) fail("zlib: the JDK reads other bytes, round " + round);
            if (!Arrays.equals(data, Zlib.inflating(new java.io.ByteArrayInputStream(theirs.toByteArray())).readAllBytes())) {
                fail("zlib: Rust reads other bytes, round " + round);
            }
            byte[] exact = new byte[data.length];
            Zlib.inflateInto(theirs.toByteArray(), exact);
            if (!Arrays.equals(data, exact)) fail("zlib: the packet inflate differs, round " + round);
            streams += 3;
        }
        // a stream shorter than the buffer asked for leaves zeros, not the last packet's bytes
        byte[] longer = new byte[4096];
        Arrays.fill(longer, (byte) 7);
        Zlib.inflateInto(jdkDeflate(longer), new byte[longer.length]);
        byte[] shorter = new byte[longer.length];
        Zlib.inflateInto(jdkDeflate(new byte[] {1, 2, 3}), shorter);
        if (!Arrays.equals(shorter, Arrays.copyOf(new byte[] {1, 2, 3}, longer.length))) fail("zlib: a short stream left old bytes behind");
        System.out.println("zlib streams equal: " + streams);
    }

    /** the JNI side of the connection's zstd stream: blocks of one stream come back, a wrong length fails */
    private static void zstd() {
        long out = Zstd.newCompressor(3), back = Zstd.newDecompressor();
        for (int length : new int[] {300, 300, 70_000, 1}) {
            java.nio.ByteBuffer plain = java.nio.ByteBuffer.allocateDirect(length);
            for (int i = 0; i < length; i++) plain.put(i, (byte) (i % 251));
            java.nio.ByteBuffer packed = java.nio.ByteBuffer.allocateDirect(length + 512), read = java.nio.ByteBuffer.allocateDirect(length);
            int n = Zstd.compress(out, plain, length, packed, packed.capacity());
            if (n <= 0 || Zstd.decompress(back, packed, n, read, length) != length || !read.equals(plain)) fail("zstd: " + length + " bytes differ");
        }
        Zstd.freeCompressor(out);
        Zstd.freeDecompressor(back);
    }

    private static byte[] jdkDeflate(byte[] data) throws java.io.IOException {
        java.io.ByteArrayOutputStream packed = new java.io.ByteArrayOutputStream();
        try (var out = new java.util.zip.DeflaterOutputStream(packed)) {
            out.write(data);
        }
        return packed.toByteArray();
    }

    // ------------------------------------------------------------------------------------------------ vectors

    /** The bytes of native/selftest/vectors.bin: small recorded cases, results from vanilla and Embium's Java. */
    static byte[] vectors() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        put(out, 0x56504C53);
        put(out, 0);
        SplittableRandom r = new SplittableRandom(7);
        NormalNoise normal = NormalNoise.create(new XoroshiroRandomSource(11), -7, 1.0, 1.0, 0.5, 0.0, 0.25);
        double[][] np = new double[3][96];
        double[] normalOut = new double[96];
        for (int i = 0; i < 96; i++) {
            // a NaN's bits are not fixed by Java: the recorded cases hold none
            do {
                for (int a = 0; a < 3; a++) np[a][i] = i < 8 ? new double[]{0, -0.0, 1, -1, 3.3554432E7, 0.5, 1e10, 123.456}[i] : coordinate(r);
                normalOut[i] = normal.getValue(np[0][i], np[1][i], np[2][i]);
            } while (Double.isNaN(normalOut[i]));
        }
        noiseCase(out, programNormal(normal), np, normalOut);
        BlendedNoise blended = BlendedNoise.createUnseeded(0.25, 0.125, 80, 160, 8).withNewRandom(new XoroshiroRandomSource(13));
        double[][] bp = new double[3][96];
        for (int i = 0; i < 96; i++) {
            bp[0][i] = blockCoordinate(r);
            bp[1][i] = r.nextInt(-64, 320);
            bp[2][i] = blockCoordinate(r);
        }
        double[] blendedOut = new double[96];
        for (int i = 0; i < 96; i++) {
            blendedOut[i] = blended.compute(new DensityFunction.SinglePointContext((int) bp[0][i], (int) bp[1][i], (int) bp[2][i]));
        }
        noiseCase(out, programBlended(blended), bp, blendedOut);
        Grid grid = grid(new SplittableRandom(17), 3, 6);
        Grid walked = grid.copy();
        ByteBuffer queue = ByteBuffer.allocateDirect(grid.cellCount * 4).order(LE);
        int length = GridWalkRef.walk(walked.frame, walked.cells, queue);
        put(out, grid.frame.capacity());
        put(out, grid.cells.capacity());
        put(out, length);
        put(out, 0);
        bytes(out, bytes(grid.frame));
        bytes(out, bytes(grid.cells));
        bytes(out, bytes(walked.cells));
        byte[] entries = new byte[length * 4];
        queue.get(0, entries);
        bytes(out, entries);
        DensityVectors.add(out);
        return out.toByteArray();
    }

    private static void noiseCase(ByteArrayOutputStream out, ByteBuffer program, double[][] points, double[] results) {
        byte[] code = bytes(program);
        put(out, code.length);
        put(out, results.length);
        bytes(out, code);
        ByteBuffer data = ByteBuffer.allocate(results.length * 24).order(LE);
        for (double[] axis : points) for (double v : axis) data.putDouble(v);
        bytes(out, data.array());
        ByteBuffer expected = ByteBuffer.allocate(results.length * 8).order(LE);
        for (double v : results) expected.putLong(Double.doubleToRawLongBits(v));
        bytes(out, expected.array());
    }

    static byte[] bytes(ByteBuffer buffer) {
        byte[] array = new byte[buffer.limit() == 0 ? buffer.capacity() : buffer.limit()];
        buffer.get(0, array);
        return array;
    }

    static void put(ByteArrayOutputStream out, int value) {
        out.writeBytes(ByteBuffer.allocate(4).order(LE).putInt(value).array());
    }

    /** The bytes, then zero padding to 8. */
    static void bytes(ByteArrayOutputStream out, byte[] data) {
        out.writeBytes(data);
        out.writeBytes(new byte[((data.length + 7) & ~7) - data.length]);
    }
}
