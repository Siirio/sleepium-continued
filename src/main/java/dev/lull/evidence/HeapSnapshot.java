package dev.lull.evidence;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.management.JMException;
import javax.management.ObjectName;

/**
 * The class histogram (DiagnosticCommand gcClassHistogram: a full collection, then live objects only, also with
 * -XX:+DisableExplicitGC) and the heap right after it. Freezes the game for seconds: never inside a measured window.
 *
 * @param liveBytes   the histogram's total: bytes of every reachable object
 * @param afterGc     the heap pools' usage as the last collection left it
 * @param collections collections counted during the call (0: the numbers are not from after a collection)
 */
public record HeapSnapshot(String point, String file, long instances, long liveBytes, long afterGc, long used, long committed,
        long max, long nonHeapUsed, long collections) {
    private static final Pattern TOTAL = Pattern.compile("(?m)^Total\\s+(\\d+)\\s+(\\d+)\\s*$");
    private static final Pattern POINT = Pattern.compile("[A-Za-z0-9_-]+");

    public record Totals(long instances, long bytes) {}

    public static HeapSnapshot take(Path dir, String point) throws IOException, JMException {
        Objects.requireNonNull(dir, "dir");
        Objects.requireNonNull(point, "point");
        if (!POINT.matcher(point).matches()) throw new IllegalArgumentException("point: " + point);
        long before = collectionCount();
        String histogram = (String) ManagementFactory.getPlatformMBeanServer().invoke(
                new ObjectName("com.sun.management:type=DiagnosticCommand"), "gcClassHistogram",
                new Object[] {new String[0]}, new String[] {String[].class.getName()});
        long afterGc = 0;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            MemoryUsage usage = pool.getType() == MemoryType.HEAP ? pool.getCollectionUsage() : null;
            if (usage != null) afterGc += usage.getUsed();
        }
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        MemoryUsage heap = memory.getHeapMemoryUsage();
        long collections = collectionCount() - before;
        String file = "heap-" + point + ".txt";
        Files.writeString(dir.resolve(file), histogram);
        Totals totals = parseTotals(histogram);
        return new HeapSnapshot(point, file, totals.instances(), totals.bytes(), afterGc, heap.getUsed(), heap.getCommitted(),
                heap.getMax(), memory.getNonHeapMemoryUsage().getUsed(), collections);
    }

    public static Totals parseTotals(String histogram) {
        Objects.requireNonNull(histogram, "histogram");
        Matcher m = TOTAL.matcher(histogram);
        if (!m.find()) throw new IllegalArgumentException("histogram without a Total line, length " + histogram.length());
        return new Totals(Long.parseLong(m.group(1)), Long.parseLong(m.group(2)));
    }

    private static long collectionCount() {
        long count = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) count += Math.max(0, gc.getCollectionCount());
        return count;
    }
}
