package dev.lull.ui;

import java.util.HashMap;
import java.util.Map;

/**
 * The stutter catcher (-Dsleep.stutterSamples=true, or the same key in config/sleepium.properties; off by default): once
 * a frame has run {@code sleep.stutterSamples.ms} (default 40) on the thread that starts frames, a daemon thread copies
 * that thread's stack every 2 ms until the next frame begins. When the HUD calls the frame a stutter, its samples are
 * written under the stutter's line in logs/sleepium-stutters.log (Hud.stutter); the samples of a frame that was not a
 * stutter are dropped. Frames under the threshold are never sampled, so the cost is only inside slow frames.
 *
 * <p>Measurement only: it changes nothing in the game. The thread sampled is the one that runs RenderTickEvent START (the
 * game's main thread with Sleepium's defaults; with lab.decoupled it is the frame thread).
 */
final class StutterSampler {
    private StutterSampler() {}

    static final boolean ON = Boolean.getBoolean("sleep.stutterSamples");
    private static final long AFTER_NS = Long.getLong("sleep.stutterSamples.ms", 40L) * 1_000_000L;
    /** frames kept per sample (below the JDK's own), and distinct stacks written per stutter */
    private static final int DEPTH = 16, STACKS = 8;

    private static volatile Thread frameThread;
    private static volatile long frameStart;
    private static final Map<String, int[]> SAMPLES = new HashMap<>();
    private static int total;
    private static Thread sampler;

    /**
     * A frame begins at {@code now} on the calling thread: returns the last frame's samples as log lines (empty when none
     * were taken) and starts watching the new frame.
     */
    static synchronized String frameStart(long now) {
        String last = summary();
        SAMPLES.clear();
        total = 0;
        frameThread = Thread.currentThread();
        frameStart = now;
        if (sampler == null) {
            sampler = new Thread(StutterSampler::loop, "sleepium-stutter-sampler");
            sampler.setDaemon(true);
            sampler.start();
        }
        return last;
    }

    private static String summary() {
        if (total == 0) return "";
        StringBuilder sb = new StringBuilder(String.format(java.util.Locale.ROOT, "  %d samples, every 2 ms after %d ms:%n", total, AFTER_NS / 1_000_000L));
        int[] shown = {0};
        SAMPLES.entrySet().stream().sorted((a, b) -> b.getValue()[0] - a.getValue()[0]).limit(STACKS).forEach(e -> {
            shown[0] += e.getValue()[0];
            sb.append("    ").append(e.getValue()[0]).append("x ").append(e.getKey()).append(System.lineSeparator());
        });
        if (shown[0] < total) sb.append("    (").append(total - shown[0]).append(" more in other stacks)").append(System.lineSeparator());
        return sb.toString();
    }

    private static void loop() {
        while (true) {
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                return;
            }
            long s = frameStart;
            Thread t = frameThread;
            if (s == 0 || t == null || System.nanoTime() - s < AFTER_NS) continue;
            String where = where(t.getStackTrace());
            synchronized (StutterSampler.class) {
                if (frameStart != s) continue;   // the frame ended while the stack was copied
                SAMPLES.computeIfAbsent(where, k -> new int[1])[0]++;
                total++;
            }
        }
    }

    /** the stack from where the thread is (that frame always, with its line) to its callers, DEPTH frames, the JDK's other frames skipped */
    private static String where(StackTraceElement[] st) {
        StringBuilder b = new StringBuilder();
        int n = 0;
        for (int i = 0; i < st.length && n < DEPTH; i++) {
            StackTraceElement e = st[i];
            String c = e.getClassName();
            if (i > 0 && (c.startsWith("java.") || c.startsWith("jdk.") || c.startsWith("sun."))) continue;
            if (n > 0) b.append(" < ");
            b.append(c.substring(c.lastIndexOf('.') + 1)).append('.').append(e.getMethodName());
            if (i == 0) b.append(':').append(e.getLineNumber());
            n++;
        }
        return n == 0 ? "(no stack)" : b.toString();
    }
}
