package dev.lull.startup;

import java.lang.management.ManagementFactory;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The start's own log: one line per stage, each with the milliseconds since the JVM started, so the next launch's log
 * shows where the time to the menu went. Log only: nothing here changes what the game loads or in what order.
 * Every line starts with {@code [sleep/startup]}.
 */
public final class StartupMarks {
    private static final long JVM_START = jvmStart();
    private static final AtomicLong MENU_AT = new AtomicLong();

    private StartupMarks() {}

    private static long jvmStart() {
        try {
            return ManagementFactory.getRuntimeMXBean().getStartTime();
        } catch (Throwable unavailable) {
            return System.currentTimeMillis();
        }
    }

    /** milliseconds since the JVM started */
    public static long sinceStart() {
        return System.currentTimeMillis() - JVM_START;
    }

    /** one line of the start's log */
    public static void line(String text) {
        System.out.println("[sleep/startup] +" + sinceStart() + " ms " + text);
    }

    /** the loading screen went away for the first time: the menu is up. True once only. */
    public static boolean menuReached() {
        return MENU_AT.compareAndSet(0, Math.max(1, sinceStart()));
    }

    /** milliseconds from the JVM start to the menu, 0 before it */
    public static long menuAt() {
        return MENU_AT.get();
    }
}
