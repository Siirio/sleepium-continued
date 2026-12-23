package dev.lull.evidence;

import com.mojang.logging.LogUtils;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;

/**
 * A background thread writing one row per interval: process working set and private bytes, Java heap and non-heap,
 * the direct and mapped buffer pools. LWJGL's own native allocations are in no pool: they show in private bytes only.
 * While a phase is held (a scored window) rows stay in memory and reach the file afterwards.
 */
public final class MemorySampler implements AutoCloseable {
    public static final String HEADER = "qpc_ms,elapsed_s,phase,working_set,peak_working_set,private_bytes,heap_used,heap_committed,nonheap_used,direct_used,direct_count,mapped_used,mapped_count";
    private static final Logger LOGGER = LogUtils.getLogger();

    private final Optional<ProcessMemory> process;
    private final BufferedWriter out;
    private final long intervalMillis;
    private final long startNanos = System.nanoTime();
    private final Thread thread;
    private volatile Phase phase = new Phase("start", false);
    private volatile boolean stopping;

    private MemorySampler(Path file, long intervalMillis, Optional<ProcessMemory> process) throws IOException {
        this.process = process;
        this.intervalMillis = intervalMillis;
        this.out = Files.newBufferedWriter(file);
        out.write(HEADER);
        out.newLine();
        this.thread = new Thread(this::run, "sleep-evidence-memory");
        thread.setDaemon(true);
    }

    public static MemorySampler start(Path file, long intervalMillis, Optional<ProcessMemory> process) throws IOException {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(process, "process");
        if (intervalMillis <= 0) throw new IllegalArgumentException("intervalMillis: " + intervalMillis);
        MemorySampler sampler = new MemorySampler(file, intervalMillis, process);
        sampler.thread.start();
        return sampler;
    }

    private record Phase(String name, boolean held) {}

    /** what the next rows are labelled with; {@code held}: nothing is written to the file while it lasts */
    public void phase(String name, boolean held) {
        phase = new Phase(Objects.requireNonNull(name, "name"), held);
    }

    private void run() {
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        List<BufferPoolMXBean> pools = ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class);
        StringBuilder waiting = new StringBuilder();
        try (out) {
            try {
                while (!stopping) {
                    Phase current = phase;
                    waiting.append(row(memory, pools, current.name())).append(System.lineSeparator());
                    if (!current.held()) write(waiting);
                    Thread.sleep(intervalMillis);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            write(waiting);
        } catch (IOException e) {
            LOGGER.error("evidence: memory sampling stopped, the file cannot be written", e);
        }
    }

    private void write(StringBuilder rows) throws IOException {
        out.append(rows);
        out.flush();
        rows.setLength(0);
    }

    private String row(MemoryMXBean memory, List<BufferPoolMXBean> pools, String phaseName) {
        long now = System.nanoTime();
        String clock = process.map(p -> String.format(Locale.ROOT, "%.3f", p.counterMillisAt(now))).orElse("");
        String native_ = process.flatMap(ProcessMemory::counters)
                .map(c -> c.workingSet() + "," + c.peakWorkingSet() + "," + c.privateBytes()).orElse(",,");
        MemoryUsage heap = memory.getHeapMemoryUsage();
        long directUsed = 0, directCount = 0, mappedUsed = 0, mappedCount = 0;
        for (BufferPoolMXBean pool : pools) {
            if (pool.getName().equals("direct")) {
                directUsed += pool.getMemoryUsed();
                directCount += pool.getCount();
            } else {
                mappedUsed += pool.getMemoryUsed();
                mappedCount += pool.getCount();
            }
        }
        return String.format(Locale.ROOT, "%s,%.3f,%s,%s,%d,%d,%d,%d,%d,%d,%d", clock, (now - startNanos) / 1e9, phaseName, native_,
                heap.getUsed(), heap.getCommitted(), memory.getNonHeapMemoryUsage().getUsed(), directUsed, directCount, mappedUsed, mappedCount);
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
