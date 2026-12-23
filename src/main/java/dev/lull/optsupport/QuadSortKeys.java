package dev.lull.optsupport;

import java.util.Arrays;

/**
 * The index order vanilla 1.20.1 gives a translucent or HUD quad list ({@code VertexSorting.byDistance}): the indices
 * 0..n-1 sorted by key, descending by {@link Float#compare}, equal keys in index order. Same answer as vanilla's
 * {@code IntArrays.mergeSort} with a comparator, bit for bit, without boxing a comparator call per step: a list whose keys
 * already fall (the usual HUD, one depth for every quad) is recognised in one pass and costs no sort at all, any other
 * list is sorted as packed longs (key above, index below, so no two entries tie and stability is free).
 * No Minecraft class: checked in a plain JVM (QuadSortChecks).
 */
public final class QuadSortKeys {
    private QuadSortKeys() {}

    /** A new array with the vanilla order of {@code keys}; {@code keys} is not changed. */
    public static int[] orderDescending(float[] keys) {
        int n = keys.length;
        int[] order = new int[n];
        if (isIdentity(keys)) {
            for (int i = 1; i < n; i++) order[i] = i;
            return order;
        }
        long[] packed = new long[n];
        for (int i = 0; i < n; i++) {
            // floatToIntBits gives every NaN one pattern; the xor makes the int order the Float.compare order
            // (-0.0 below 0.0, NaN above +Infinity); the complement turns "descending" into "ascending"
            int bits = Float.floatToIntBits(keys[i]);
            int ordered = bits ^ ((bits >> 31) & 0x7fffffff);
            packed[i] = ((long) ~ordered << 32) | i;
        }
        Arrays.sort(packed);
        for (int i = 0; i < n; i++) order[i] = (int) packed[i];
        return order;
    }

    /** True when {@link #orderDescending} would answer 0..n-1: no key is followed by a bigger one under {@link Float#compare}. */
    public static boolean isIdentity(float[] keys) {
        for (int i = 1; i < keys.length; i++) {
            if (Float.compare(keys[i - 1], keys[i]) < 0) return false;
        }
        return true;
    }
}
