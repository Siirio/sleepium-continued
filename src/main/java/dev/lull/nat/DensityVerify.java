package dev.lull.nat;

import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * -Dlab.native.density.verify=N (default 0, off): for the first N slice fills of the JVM that the native density column
 * would answer, vanilla fills the array as it does without the library and the native column's answer is computed
 * afterwards and compared bit for bit ({@code NoiseColumnMixin}). The first difference is logged with the interpolator,
 * the point, both values and the program's dump, and stops the game with the exception of an unusable library: a world
 * that differs from vanilla's must not be built silently. Every verified fill is also vanilla's own, so a run with the
 * switch on builds exactly the world one without it builds.
 *
 * <p>Two NaNs count as equal (Java does not fix a NaN's payload); everything else is compared as raw bits, so 0.0 and
 * -0.0 differ.
 */
public final class DensityVerify {
    public static final String SWITCH = "lab.native.density.verify";
    private static final Logger LOG = LoggerFactory.getLogger("sleep");
    private static final int LIMIT = Math.max(0, Integer.getInteger(SWITCH, 0));
    private static final AtomicInteger TAKEN = new AtomicInteger();
    private static final AtomicInteger AGREED = new AtomicInteger();

    private DensityVerify() {}

    /** Whether this fill is one of the first N: the switch's budget is spent here, once per fill. */
    public static boolean take() {
        return LIMIT > 0 && TAKEN.get() < LIMIT && TAKEN.incrementAndGet() <= LIMIT;
    }

    /** The first point where the two arrays differ, or -1. */
    static int firstDifference(double[] vanilla, double[] answer) {
        if (vanilla.length != answer.length) return Math.min(vanilla.length, answer.length);
        for (int i = 0; i < vanilla.length; i++) {
            if (Double.doubleToRawLongBits(vanilla[i]) != Double.doubleToRawLongBits(answer[i])
                    && !(Double.isNaN(vanilla[i]) && Double.isNaN(answer[i]))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Compares what vanilla filled with the native column's answer; throws {@link NativeLoader.NativeRequiredException}
     * on a difference.
     *
     * @param interpolator the interpolator's number in its chunk, for the message
     */
    public static void compare(int interpolator, double[] vanilla, double[] answer, DensityColumn column) {
        int at = firstDifference(vanilla, answer);
        if (at < 0) {
            int agreed = AGREED.incrementAndGet();
            if (agreed == 1 || agreed == LIMIT || agreed % 500 == 0) {
                LOG.info("[sleep/native] density verify: {} of {} fills equal vanilla's bit for bit so far", agreed, LIMIT);
            }
            return;
        }
        String message = "the native density column gives other bits than vanilla: interpolator " + interpolator + ", point " + at
                + " of " + vanilla.length + ", vanilla " + (at < vanilla.length ? vanilla[at] + " (0x" + Long.toHexString(Double.doubleToRawLongBits(vanilla[at])) + ")" : "none")
                + ", native " + (at < answer.length ? answer[at] + " (0x" + Long.toHexString(Double.doubleToRawLongBits(answer[at])) + ")" : "none")
                + ". There is no Java fallback: the game stops. Switch the check off with -D" + SWITCH + "=0, native density off with -Dlab.native.noise=false.";
        LOG.error("[sleep/native] {}\nprogram:\n{}", message, column.dump());
        throw new NativeLoader.NativeRequiredException(message);
    }
}
