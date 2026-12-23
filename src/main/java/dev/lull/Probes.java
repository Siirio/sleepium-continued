package dev.lull;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * The places working code reports to the measurement tools. Empty in the release jar; {@link DiagTools} fills them in a
 * dev run or a {@code -Pdiag} jar. Working code must not name a measurement class itself: the release jar leaves them
 * out (release-exclude.txt) and {@code releaseCheck} fails the build on such a reference.
 */
public final class Probes {
    public interface Draw {
        void section(String name);

        void phaseBegin(int phase);

        void phaseEnd(int phase);
    }

    public interface IoBatch {
        void batch(String type, int chunks, long nanos, int pending);
    }

    /** -Dsleep.drawStats: the callers build section names only when it is set */
    public static final boolean DRAW_ON = Boolean.getBoolean("sleep.drawStats");
    public static volatile Draw draw;
    public static volatile IoBatch io;
    /** a client frame recording is running */
    public static volatile BooleanSupplier meter;
    /** the recording's index of the next frame */
    public static volatile IntSupplier meterFrame;
    /** (connection, packet): a batched packet written without doSendPacket */
    public static volatile BiConsumer<Object, Object> netOut;

    private Probes() {}

    public static void section(String name) {
        Draw d = draw;
        if (d != null) d.section(name);
    }

    public static void phaseBegin(int phase) {
        Draw d = draw;
        if (d != null) d.phaseBegin(phase);
    }

    public static void phaseEnd(int phase) {
        Draw d = draw;
        if (d != null) d.phaseEnd(phase);
    }

    public static boolean measuring() {
        BooleanSupplier m = meter;
        return m != null && m.getAsBoolean();
    }

    public static int frameIndex() {
        IntSupplier f = meterFrame;
        return f == null ? 0 : f.getAsInt();
    }
}
