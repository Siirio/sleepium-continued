package dev.lull.unit;

import it.unimi.dsi.fastutil.ints.IntArrays;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Random;

/**
 * H1 checks (spec: workstations/SleepiumContinued/goals/wave1-test-spec.md): {@code dev.lull.optsupport.QuadSortKeys}
 * must give exactly what vanilla 1.20.1 {@code VertexSorting.byDistance} gives: the indices sorted by key, descending
 * by {@code Float.compare}, stable. The class under test is reached by reflection so this file compiles before it
 * exists and the missing class or method is the failure message. Run with {@code gradlew --offline unitWave1}.
 */
public final class QuadSortChecks {
    private QuadSortChecks() {}

    private static final String TARGET = "dev.lull.optsupport.QuadSortKeys";
    private static final int[] SIZES = {0, 1, 2, 3, 16, 17, 100, 1770, 5000};

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        sizesWithTies();
        shapes();
        specialValues();
        isIdentity();
        speed();
        System.out.println("quad sort checks passed");
    }

    /** exactly the vanilla call: keys per quad, then a stable descending merge sort of the indices */
    static int[] reference(float[] keys) {
        int[] indices = new int[keys.length];
        for (int i = 0; i < indices.length; i++) indices[i] = i;
        IntArrays.mergeSort(indices, (a, b) -> Float.compare(keys[b], keys[a]));
        return indices;
    }

    private static void sizesWithTies() {
        Random random = new Random(20261217L);
        float[] pool = {0f, 1f, 2f, 3.5f, -1f, 100f, 1e-30f, 0.25f};
        for (int size : SIZES) {
            for (int variant = 0; variant < 6; variant++) {
                float[] keys = new float[size];
                for (int i = 0; i < size; i++) {
                    keys[i] = switch (variant) {
                        case 0 -> pool[random.nextInt(3)];                      // heavy ties, three values
                        case 1 -> pool[random.nextInt(pool.length)];            // ties
                        case 2 -> random.nextFloat() * 1000f;                   // mostly distinct
                        case 3 -> (float) random.nextInt(5);                    // ties, integers
                        case 4 -> -random.nextFloat();                          // negatives
                        default -> Math.round(random.nextGaussian() * 4) * 0.5f; // clustered
                    };
                }
                matches(keys, "size " + size + " variant " + variant);
            }
        }
    }

    private static void shapes() {
        for (int size : SIZES) {
            float[] equal = new float[size];
            Arrays.fill(equal, 7.5f);
            matches(equal, "all equal, size " + size);

            float[] zeros = new float[size];
            matches(zeros, "all zero, size " + size);

            float[] nonIncreasing = new float[size];
            for (int i = 0; i < size; i++) nonIncreasing[i] = size - i;
            matches(nonIncreasing, "strictly decreasing, size " + size);

            float[] decreasingTies = new float[size];
            for (int i = 0; i < size; i++) decreasingTies[i] = (size - i) / 3;
            matches(decreasingTies, "non-increasing with ties, size " + size);

            float[] increasing = new float[size];
            for (int i = 0; i < size; i++) increasing[i] = i;
            matches(increasing, "strictly increasing, size " + size);

            float[] increasingTies = new float[size];
            for (int i = 0; i < size; i++) increasingTies[i] = i / 4;
            matches(increasingTies, "non-decreasing with ties, size " + size);

            float[] sawtooth = new float[size];
            for (int i = 0; i < size; i++) sawtooth[i] = i % 7;
            matches(sawtooth, "sawtooth, size " + size);

            // one element out of an otherwise non-increasing run, at the start, middle and end
            for (int at : new int[] {0, size / 2, size - 1}) {
                if (size < 2) continue;
                float[] almost = nonIncreasing.clone();
                almost[at] = at == 0 ? -5f : 1e9f;
                matches(almost, "one displaced key at " + at + ", size " + size);
            }
        }
        // the identity answer must be the plain 0..n-1, not just an equal sort
        float[] equal = new float[1770];
        Arrays.fill(equal, 3f);
        int[] answer = orderDescending(equal);
        for (int i = 0; i < answer.length; i++) check(answer[i] == i, "all-equal keys keep index order, index " + i);
    }

    private static void specialValues() {
        float noncanonicalNaN = Float.intBitsToFloat(0x7fc00001);
        float negativeNaN = Float.intBitsToFloat(0xffc00000);
        float[][] cases = {
            {-0.0f, 0.0f},
            {0.0f, -0.0f},
            {0.0f, -0.0f, 0.0f, -0.0f, 0.0f, -0.0f},
            {-0.0f, -0.0f, 0.0f, 0.0f},
            {Float.NaN, 1f, Float.NaN, 2f, Float.NaN},
            {1f, Float.NaN},
            {Float.NaN, Float.NaN, Float.NaN},
            {Float.NaN, noncanonicalNaN, negativeNaN, 5f, Float.NaN},
            {noncanonicalNaN, 3f, Float.NaN, negativeNaN, 3f, Float.POSITIVE_INFINITY},
            {Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0f, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY},
            {Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY},
            {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY},
            {Float.MAX_VALUE, Float.POSITIVE_INFINITY, -Float.MAX_VALUE, Float.NEGATIVE_INFINITY, Float.MIN_VALUE, -Float.MIN_VALUE},
            {Float.MIN_VALUE, 0f, -Float.MIN_VALUE, -0.0f},
            {Float.NaN, Float.POSITIVE_INFINITY, 1f, 0f, -0.0f, -1f, Float.NEGATIVE_INFINITY},
        };
        for (int i = 0; i < cases.length; i++) matches(cases[i], "special case " + i + " " + Arrays.toString(cases[i]));

        // a long mix of every special value with ties, in a size past the merge sort's insertion cutoff
        float[] special = {0f, -0.0f, Float.NaN, noncanonicalNaN, negativeNaN, Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY, 1f, -1f, Float.MIN_VALUE};
        Random random = new Random(7L);
        for (int size : new int[] {17, 100, 1770, 5000}) {
            float[] keys = new float[size];
            for (int i = 0; i < size; i++) keys[i] = special[random.nextInt(special.length)];
            matches(keys, "special mix, size " + size);
        }
    }

    private static void isIdentity() {
        // non-increasing under Float.compare: equal keys and a falling run are the identity, anything rising is not
        check(identity(new float[0]), "empty is the identity");
        check(identity(new float[] {5f}), "one key is the identity");
        check(identity(new float[] {3f, 3f, 3f}), "equal keys are the identity");
        check(identity(new float[] {3f, 2f, 2f, -1f}), "non-increasing is the identity");
        check(identity(new float[] {Float.NaN, Float.POSITIVE_INFINITY, 1f, 0.0f, -0.0f, Float.NEGATIVE_INFINITY}),
                "NaN first, then infinity down to -infinity, is the identity");
        check(identity(new float[] {Float.NaN, Float.intBitsToFloat(0x7fc00001), Float.NaN}), "NaNs are equal keys");
        check(!identity(new float[] {1f, 2f}), "rising pair is not the identity");
        check(!identity(new float[] {3f, 2f, 2f, 2.5f}), "a rise at the end is not the identity");
        check(!identity(new float[] {1f, Float.NaN}), "a NaN after a number sorts first: not the identity");
        check(!identity(new float[] {-0.0f, 0.0f}), "-0.0 before 0.0 sorts 0.0 first: not the identity");
        check(identity(new float[] {0.0f, -0.0f}), "0.0 before -0.0 is the identity");
        check(!identity(new float[] {Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY}), "infinities rising");

        // identity(keys) must be the same statement as "the sort returns 0..n-1", for every random input
        Random random = new Random(11L);
        float[] pool = {0f, -0.0f, 1f, 2f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY};
        for (int round = 0; round < 3000; round++) {
            int size = random.nextInt(8);
            float[] keys = new float[size];
            for (int i = 0; i < size; i++) keys[i] = pool[random.nextInt(pool.length)];
            if (random.nextBoolean()) Arrays.sort(keys);                       // often ascending
            if (random.nextInt(3) == 0) {                                      // often descending
                for (int i = 0; i < size / 2; i++) {
                    float t = keys[i];
                    keys[i] = keys[size - 1 - i];
                    keys[size - 1 - i] = t;
                }
            }
            int[] ref = reference(keys);
            boolean isId = true;
            for (int i = 0; i < ref.length; i++) isId &= ref[i] == i;
            check(identity(keys) == isId, "isIdentity agrees with the vanilla order for " + Arrays.toString(keys)
                    + ": expected " + isId);
        }
        // and on big inputs
        float[] big = new float[5000];
        for (int i = 0; i < big.length; i++) big[i] = 5000 - i / 2;
        check(identity(big), "5000 non-increasing keys");
        big[4321] = 1e9f;
        check(!identity(big), "5000 keys with one rise");
    }

    /** prints, does not assert */
    private static void speed() {
        float[] equal = new float[1770];
        Arrays.fill(equal, 12.5f);
        float[] random = new float[1770];
        Random generator = new Random(3L);
        for (int i = 0; i < random.length; i++) random[i] = generator.nextFloat() * 64f;
        System.out.println("quad sort speed, 1770 keys: equal keys " + nanos(equal) + " ns, random keys " + nanos(random)
                + " ns, vanilla mergeSort " + referenceNanos(equal) + " / " + referenceNanos(random) + " ns (equal / random)");
    }

    private static long nanos(float[] keys) {
        long best = Long.MAX_VALUE;
        int sink = 0;
        for (int round = 0; round < 400; round++) {
            long start = System.nanoTime();
            sink += orderDescending(keys).length;
            long took = System.nanoTime() - start;
            if (round >= 100) best = Math.min(best, took);
        }
        if (sink == 42) System.out.print("");
        return best;
    }

    private static long referenceNanos(float[] keys) {
        long best = Long.MAX_VALUE;
        int sink = 0;
        for (int round = 0; round < 400; round++) {
            long start = System.nanoTime();
            sink += reference(keys).length;
            long took = System.nanoTime() - start;
            if (round >= 100) best = Math.min(best, took);
        }
        if (sink == 42) System.out.print("");
        return best;
    }

    // ---- helpers ----------------------------------------------------------------------------------------------

    private static void matches(float[] keys, String what) {
        float[] before = keys.clone();
        int[] expected = reference(keys);
        int[] actual = orderDescending(keys);
        check(actual != null, what + ": null result");
        check(actual.length == expected.length, what + ": length " + actual.length + " but expected " + expected.length);
        for (int i = 0; i < expected.length; i++) {
            if (actual[i] != expected[i]) {
                throw new AssertionError(what + ": differs from vanilla at position " + i + ": expected " + expected[i]
                        + " but was " + actual[i]);
            }
        }
        check(sameBits(before, keys), what + ": the key array was modified");
        check(orderDescending(keys) != actual || keys.length == 0, what + ": a fresh array is returned each time");
    }

    private static boolean sameBits(float[] a, float[] b) {
        if (a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Float.floatToRawIntBits(a[i]) != Float.floatToRawIntBits(b[i])) return false;
        return true;
    }

    private static int[] orderDescending(float[] keys) {
        return (int[]) call("orderDescending", keys);
    }

    private static boolean identity(float[] keys) {
        return (boolean) call("isIdentity", keys);
    }

    private static Object call(String method, float[] keys) {
        Class<?> type;
        try {
            type = Class.forName(TARGET);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("missing class " + TARGET, e);
        } catch (LinkageError e) {
            throw new AssertionError("class " + TARGET + " cannot initialise in a plain JVM: " + e, e);
        }
        Method found;
        try {
            found = type.getMethod(method, float[].class);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("missing public static method " + TARGET + "." + method + "(float[])", e);
        }
        if (!java.lang.reflect.Modifier.isStatic(found.getModifiers())) {
            throw new AssertionError(TARGET + "." + method + " must be static");
        }
        try {
            return found.invoke(null, (Object) keys);
        } catch (IllegalAccessException e) {
            throw new AssertionError(TARGET + "." + method + " must be public", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError(TARGET + "." + method + " threw " + e.getCause(), e.getCause());
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
