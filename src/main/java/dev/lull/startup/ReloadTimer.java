package dev.lull.startup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Time of every reload listener of one resource reload (client resources or server data): what each spent in its own
 * {@code reload} call, in tasks it gave the background executor, and in tasks it gave the game executor (the apply
 * step, which blocks the screen), and when it was done. Each listener is handed to the reload wrapped in a
 * {@link Timed}: the wrapper passes its arguments through, wraps only the two executors (the task runs as before, with
 * a clock around it) and returns the delegate's own future. The reload manager's own list is not changed. Log only.
 */
public final class ReloadTimer {
    private static final long LISTED_NANOS = 25_000_000L;
    private static final int TOP = 24;

    private final String label;
    private final long start = System.nanoTime();
    private final long startedAtMs = StartupMarks.sinceStart();
    private final List<Row> rows = new ArrayList<>();
    private final AtomicInteger open = new AtomicInteger();

    /** one listener: its three clocks and the moments it passed its barrier and finished */
    private static final class Row {
        final String name;
        final LongAdder callNanos = new LongAdder(), backgroundNanos = new LongAdder(), gameNanos = new LongAdder();
        volatile long preparedAt = -1, doneAt = -1;

        Row(String name) {
            this.name = name;
        }

        long total() {
            return callNanos.sum() + backgroundNanos.sum() + gameNanos.sum();
        }
    }

    private ReloadTimer(String label) {
        this.label = label;
    }

    /**
     * @return the listeners wrapped for timing, in the same order; the given list itself when anything goes wrong
     */
    public static List<PreparableReloadListener> wrap(String label, List<PreparableReloadListener> listeners) {
        try {
            ReloadTimer timer = new ReloadTimer(label);
            List<PreparableReloadListener> wrapped = new ArrayList<>(listeners.size());
            for (PreparableReloadListener listener : listeners) {
                Row row = new Row(listener.getClass().getName());
                timer.rows.add(row);
                wrapped.add(new Timed(timer, row, listener));
            }
            timer.open.set(wrapped.size());
            StartupMarks.line(label + " reload: " + wrapped.size() + " listeners start");
            return wrapped;
        } catch (RuntimeException | Error failed) {
            return listeners;
        }
    }

    private void finished() {
        if (open.decrementAndGet() != 0) return;
        long wallMs = (System.nanoTime() - start) / 1_000_000L;
        List<Row> byCost = new ArrayList<>(rows);
        byCost.sort(Comparator.comparingLong(Row::total).reversed());
        long blocking = 0;
        for (Row row : rows) blocking += row.gameNanos.sum();
        StringBuilder out = new StringBuilder();
        out.append(label).append(" reload done after ").append(wallMs).append(" ms (").append(rows.size())
                .append(" listeners, apply tasks on the game thread ").append(blocking / 1_000_000L).append(" ms in all, begun at +")
                .append(startedAtMs).append(" ms); listeners over ").append(LISTED_NANOS / 1_000_000L)
                .append(" ms, call / background tasks / game tasks / prepared at / done at (ms after the reload began):");
        int shown = 0;
        for (Row row : byCost) {
            if (shown == TOP || row.total() < LISTED_NANOS) break;
            shown++;
            out.append("\n    ").append(row.name).append(": ").append(row.callNanos.sum() / 1_000_000L).append(" / ")
                    .append(row.backgroundNanos.sum() / 1_000_000L).append(" / ").append(row.gameNanos.sum() / 1_000_000L)
                    .append(" / ").append(row.preparedAt).append(" / ").append(row.doneAt);
        }
        StartupMarks.line(out.toString());
    }

    private long sinceStartMs() {
        return (System.nanoTime() - start) / 1_000_000L;
    }

    private static Executor timed(Executor executor, LongAdder clock) {
        return task -> executor.execute(() -> {
            long begun = System.nanoTime();
            try {
                task.run();
            } finally {
                clock.add(System.nanoTime() - begun);
            }
        });
    }

    private static final class Timed implements PreparableReloadListener {
        private final ReloadTimer timer;
        private final Row row;
        private final PreparableReloadListener delegate;

        Timed(ReloadTimer timer, Row row, PreparableReloadListener delegate) {
            this.timer = timer;
            this.row = row;
            this.delegate = delegate;
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources, ProfilerFiller preparation,
                ProfilerFiller reload, Executor backgroundExecutor, Executor gameExecutor) {
            PreparationBarrier marked = new PreparationBarrier() {
                @Override
                public <T> CompletableFuture<T> wait(T value) {
                    row.preparedAt = timer.sinceStartMs();
                    return barrier.wait(value);
                }
            };
            long begun = System.nanoTime();
            CompletableFuture<Void> future;
            try {
                future = delegate.reload(marked, resources, preparation, reload, timed(backgroundExecutor, row.backgroundNanos),
                        timed(gameExecutor, row.gameNanos));
            } finally {
                row.callNanos.add(System.nanoTime() - begun);
            }
            future.whenComplete((result, failure) -> {
                row.doneAt = timer.sinceStartMs();
                timer.finished();
            });
            return future;
        }

        @Override
        public String getName() {
            return delegate.getName();
        }
    }
}
