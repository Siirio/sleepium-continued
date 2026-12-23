package dev.lull.startup;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Clocks of the model bake events and of the one handler the first load named (the diagonal-block models PuzzlesLib
 * bakes at once, one call per block state of the game). Log only.
 */
public final class BakeMarks {
    private static final Map<String, Long> BEGUN = new ConcurrentHashMap<>();
    private static final ThreadLocal<long[]> ENTERED = ThreadLocal.withInitial(() -> new long[1]);
    private static final LongAdder CALLS = new LongAdder(), NANOS = new LongAdder(), TAKEN = new LongAdder();
    private static Method isInterrupt;
    private static boolean interruptLooked;

    private BakeMarks() {}

    public static void begin(String name) {
        BEGUN.put(name, System.nanoTime());
    }

    public static void end(String name) {
        Long begun = BEGUN.remove(name);
        if (begun != null) StartupMarks.line("model event " + name + " posted to the mods: " + (System.nanoTime() - begun) / 1_000_000L + " ms");
    }

    /** the diagonal-block handler is called */
    public static void handlerEnter() {
        ENTERED.get()[0] = System.nanoTime();
    }

    /** the diagonal-block handler returned {@code result} (an EventResultHolder: an interrupt means it made a model) */
    public static void handlerExit(Object result) {
        NANOS.add(System.nanoTime() - ENTERED.get()[0]);
        CALLS.increment();
        if (interrupts(result)) TAKEN.increment();
    }

    private static boolean interrupts(Object result) {
        try {
            if (result == null) return false;
            if (!interruptLooked) {
                interruptLooked = true;
                isInterrupt = result.getClass().getMethod("isInterrupt");
            }
            return isInterrupt != null && (boolean) isInterrupt.invoke(result);
        } catch (ReflectiveOperationException | RuntimeException unreadable) {
            isInterrupt = null;
            return false;
        }
    }

    /** after the event: what the handler's calls took of it (the rest of PuzzlesLib's loop is the eager bake) */
    public static void reportHandlers() {
        if (CALLS.sum() == 0) return;
        StartupMarks.line("diagonal-block model handler: " + CALLS.sum() + " calls, " + TAKEN.sum() + " made a model, "
                + NANOS.sum() / 1_000_000L + " ms inside the handler's own method (PuzzlesLib's \"Modifying unbaked models\" line is the loop"
                + " with its eager bakes; the difference is the baking and the loop)");
        CALLS.reset();
        NANOS.reset();
        TAKEN.reset();
    }
}
