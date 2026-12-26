package dev.lull.nat;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NativeStats {
    public enum Kernel { DENSITY, NOISE, SECTION_WALK, SHADOW_WALK, DEFLATE, INFLATE, BLEND }

    private static final Logger LOG = LoggerFactory.getLogger("sleep");
    private static final LongAdder[] CALLS = new LongAdder[Kernel.values().length];
    private static final LongAdder COMPILED = new LongAdder();
    private static final LongAdder REFUSED = new LongAdder();
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    static {
        for (int i = 0; i < CALLS.length; i++) CALLS[i] = new LongAdder();
    }

    private NativeStats() {}

    static void count(Kernel kernel) {
        CALLS[kernel.ordinal()].increment();
    }

    public static void compiled(DensityColumn column) {
        COMPILED.increment();
        String text = column.describe() + column.javaParts();
        if (SEEN.add(text)) LOG.info("[sleep/native] density compiled: {}", text);
    }

    public static void refused(String reason) {
        REFUSED.increment();
        if (SEEN.add(reason)) LOG.info("[sleep/native] density stays Java: {}", reason);
    }

    public static String summary() {
        StringBuilder text = new StringBuilder("calls");
        for (Kernel kernel : Kernel.values()) {
            text.append(' ').append(kernel.name().toLowerCase(java.util.Locale.ROOT)).append('=').append(CALLS[kernel.ordinal()].sum());
        }
        text.append("; kept buffers KB zlib=").append(BufferCounts.ZLIB.sum() >> 10)
                .append(" multidraw=").append(BufferCounts.MULTIDRAW.sum() >> 10);
        return text.append("; density interpolators compiled=").append(COMPILED.sum()).append(" java=").append(REFUSED.sum())
                .toString();
    }

    static void start() {
        Thread reporter = new Thread(() -> {
            String last = null;
            while (true) {
                try {
                    Thread.sleep(60_000);
                } catch (InterruptedException e) {
                    return;
                }
                String now = summary();
                if (!now.equals(last)) LOG.info("[sleep/native] {}", now);
                last = now;
            }
        }, "sleepium-native-stats");
        reporter.setDaemon(true);
        reporter.start();
    }
}
