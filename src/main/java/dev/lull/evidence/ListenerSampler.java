package dev.lull.evidence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * Which mod's event listener holds one thread: its stack sampled from a second thread, no listener wrapped and no
 * class changed. A sample belongs to the innermost posted event's first frame that is not dispatch machinery. Samples
 * are taken where the thread can be stopped, so the shares are estimates for whole listeners, not for single lines.
 */
public final class ListenerSampler implements AutoCloseable {
    public record Listener(String mod, String method) {}

    /** {@code listener} is empty for a sample inside an event's dispatch with no listener code on top */
    public record Attribution(boolean inEvent, Optional<Listener> listener) {}

    private static final Attribution OUTSIDE = new Attribution(false, Optional.empty());
    private static final Attribution DISPATCH = new Attribution(true, Optional.empty());

    private final Thread target;
    private final long intervalMillis;
    private final BooleanSupplier counting;
    private final Thread thread;
    private volatile boolean stopping;
    private final Map<Listener, Long> byListener = new HashMap<>();
    private long samples, inEvent;

    private ListenerSampler(Thread target, long intervalMillis, BooleanSupplier counting) {
        this.target = target;
        this.intervalMillis = intervalMillis;
        this.counting = counting;
        this.thread = new Thread(this::run, "sleep-evidence-listeners");
        thread.setDaemon(true);
    }

    public static ListenerSampler start(Thread target, long intervalMillis, BooleanSupplier counting) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(counting, "counting");
        if (intervalMillis <= 0) throw new IllegalArgumentException("intervalMillis: " + intervalMillis);
        ListenerSampler sampler = new ListenerSampler(target, intervalMillis, counting);
        sampler.thread.start();
        return sampler;
    }

    private void run() {
        while (!stopping) {
            if (counting.getAsBoolean()) add(attribute(target.getStackTrace()));
            try {
                Thread.sleep(intervalMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void add(Attribution a) {
        samples++;
        if (a.inEvent()) inEvent++;
        a.listener().ifPresent(l -> byListener.merge(l, 1L, Long::sum));
    }

    /** @param stack innermost frame first, as Thread.getStackTrace gives it */
    public static Attribution attribute(StackTraceElement[] stack) {
        Objects.requireNonNull(stack, "stack");
        for (int post = 0; post < stack.length; post++) {
            if (!isPost(stack[post])) continue;
            for (int i = post - 1; i >= 0; i--) {
                StackTraceElement frame = stack[i];
                if (isDispatch(frame)) continue;
                String mod = frame.getModuleName() != null ? frame.getModuleName() : "unnamed";
                return new Attribution(true, Optional.of(new Listener(mod, frame.getClassName() + "#" + frame.getMethodName())));
            }
            return DISPATCH;
        }
        return OUTSIDE;
    }

    private static boolean isPost(StackTraceElement frame) {
        String c = frame.getClassName();
        return frame.getMethodName().equals("post")
                && (c.equals("net.minecraftforge.eventbus.EventBus") || c.equals("dev.lull.optsupport.CompositeEventBus"));
    }

    /** Forge's bus, Sleepium's composite bus, and the classes both generate around a listener */
    private static boolean isDispatch(StackTraceElement frame) {
        String c = frame.getClassName();
        String simple = c.substring(c.lastIndexOf('.') + 1);
        return c.startsWith("net.minecraftforge.eventbus.") || c.equals("dev.lull.optsupport.CompositeEventBus")
                || c.startsWith("dev.lull.bus.") || simple.startsWith("__") || simple.contains("$$Lambda");
    }

    /** Stops sampling; the shares of the sampled time, and per frame when the window's frames are given. */
    public String stop(long frames, long windowNanos) {
        close();
        if (frames < 0 || windowNanos < 0) throw new IllegalArgumentException("frames " + frames + ", windowNanos " + windowNanos);
        double frameMillis = frames == 0 ? Double.NaN : windowNanos / 1e6 / frames;
        StringBuilder sb = new StringBuilder(String.format(Locale.ROOT,
                "# event listeners on '%s': %d samples (one asked every %d ms), %d inside an event, mean frame %.3f ms%n",
                target.getName(), samples, intervalMillis, inEvent, frameMillis));
        Map<String, Long> byMod = new HashMap<>();
        byListener.forEach((l, n) -> byMod.merge(l.mod(), n, Long::sum));
        sb.append("\n## by mod (percent of all samples, estimated ms per frame, samples)\n");
        for (Map.Entry<String, Long> e : top(byMod, byMod.size())) line(sb, e.getKey(), e.getValue(), frameMillis);
        sb.append("\n## by listener (first 60)\n");
        Map<String, Long> named = new HashMap<>();
        byListener.forEach((l, n) -> named.put(l.mod() + " " + l.method(), n));
        for (Map.Entry<String, Long> e : top(named, 60)) line(sb, e.getKey(), e.getValue(), frameMillis);
        return sb.toString();
    }

    private void line(StringBuilder sb, String name, long n, double frameMillis) {
        double share = n / (double) samples;
        sb.append(String.format(Locale.ROOT, "%6.2f%% %8.3f %8d  %s%n", share * 100, share * frameMillis, n, name));
    }

    private static List<Map.Entry<String, Long>> top(Map<String, Long> counts, int limit) {
        List<Map.Entry<String, Long>> list = new ArrayList<>(counts.entrySet());
        list.sort(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        return list.subList(0, Math.min(limit, list.size()));
    }

    @Override
    public void close() {
        stopping = true;
        thread.interrupt();
        try {
            thread.join(5_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
