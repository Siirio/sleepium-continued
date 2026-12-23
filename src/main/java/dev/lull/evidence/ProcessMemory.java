package dev.lull.evidence;

import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.LongByReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;
import java.util.Optional;

/**
 * Windows process memory and the performance counter, through JNA (Minecraft ships it). The counter is the clock
 * PresentMon stamps frames with, so a window's limits written here select the same window in its CSV.
 */
public final class ProcessMemory {
    /** sizeof(PROCESS_MEMORY_COUNTERS_EX) on x64 */
    public static final int COUNTERS_BYTES = 80;

    public interface Kernel extends Library {
        Pointer GetCurrentProcess();
        boolean K32GetProcessMemoryInfo(Pointer process, Pointer counters, int size);
        boolean QueryPerformanceCounter(LongByReference count);
        boolean QueryPerformanceFrequency(LongByReference frequency);
    }

    public record Counters(long workingSet, long peakWorkingSet, long privateBytes) {}

    private final Kernel kernel;
    private final long frequency;

    private ProcessMemory(Kernel kernel, long frequency) {
        this.kernel = kernel;
        this.frequency = frequency;
    }

    /** empty outside 64-bit Windows, or when the library cannot be loaded */
    public static Optional<ProcessMemory> open() {
        if (!Platform.isWindows() || !Platform.is64Bit()) return Optional.empty();
        try {
            Kernel kernel = Native.load("kernel32", Kernel.class);
            LongByReference frequency = new LongByReference();
            if (!kernel.QueryPerformanceFrequency(frequency) || frequency.getValue() <= 0) return Optional.empty();
            return Optional.of(new ProcessMemory(kernel, frequency.getValue()));
        } catch (UnsatisfiedLinkError e) {
            return Optional.empty();
        }
    }

    public Optional<Counters> counters() {
        // JNA 5.12, the version Minecraft ships, has no close(): the block is freed when collected
        Memory memory = new Memory(COUNTERS_BYTES);
        memory.clear();
        memory.setInt(0, COUNTERS_BYTES);
        if (!kernel.K32GetProcessMemoryInfo(kernel.GetCurrentProcess(), memory, COUNTERS_BYTES)) return Optional.empty();
        return Optional.of(decode(memory.getByteBuffer(0, COUNTERS_BYTES)));
    }

    /** PROCESS_MEMORY_COUNTERS_EX: PeakWorkingSetSize at byte 8, WorkingSetSize at 16, PrivateUsage at 72 */
    public static Counters decode(ByteBuffer counters) {
        Objects.requireNonNull(counters, "counters");
        if (counters.capacity() < COUNTERS_BYTES) throw new IllegalArgumentException("counters capacity: " + counters.capacity());
        ByteBuffer b = counters.duplicate().order(ByteOrder.nativeOrder());
        return new Counters(b.getLong(16), b.getLong(8), b.getLong(72));
    }

    /** the performance counter's time, in milliseconds, at the moment System.nanoTime() returned {@code nanoTime} */
    public double counterMillisAt(long nanoTime) {
        LongByReference count = new LongByReference();
        if (!kernel.QueryPerformanceCounter(count)) throw new IllegalStateException("QueryPerformanceCounter failed");
        long now = System.nanoTime();
        return count.getValue() * 1000.0 / frequency - (now - nanoTime) / 1e6;
    }

    public long counterFrequency() {
        return frequency;
    }
}
