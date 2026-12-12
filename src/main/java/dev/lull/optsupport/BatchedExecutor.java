package dev.lull.optsupport;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Many small tasks run by a few long ones: a task goes into a queue, and at most {@code workers} tasks of the pool
 * below take from it until it is empty. For work whose tasks never wait for one another.
 */
public final class BatchedExecutor implements Executor {
    private final Executor pool;
    private final int workers;
    private final ConcurrentLinkedQueue<Runnable> queue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger running = new AtomicInteger();

    public BatchedExecutor(Executor pool) {
        this(pool, Math.max(1, Runtime.getRuntime().availableProcessors() - 1));
    }

    BatchedExecutor(Executor pool, int workers) {
        this.pool = pool;
        this.workers = workers;
    }

    @Override
    public void execute(Runnable task) {
        queue.add(task);
        start();
    }

    private void start() {
        for (int now = running.get(); now < workers; now = running.get())
            if (running.compareAndSet(now, now + 1)) {
                pool.execute(this::drain);
                return;
            }
    }

    private void drain() {
        try {
            for (Runnable task = queue.poll(); task != null; task = queue.poll()) task.run();
        } finally {
            running.decrementAndGet();
            if (!queue.isEmpty()) start();   // added after the last poll, or left by a task that threw
        }
    }
}
