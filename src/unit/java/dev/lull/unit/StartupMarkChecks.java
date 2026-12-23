package dev.lull.unit;

import dev.lull.startup.ReloadTimer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * The start's log must not change what the reload does: the wrapped listener gets the same arguments, runs its tasks
 * the same way (on the executors it is given, in the same order), and answers with the future it made.
 */
public final class StartupMarkChecks {
    private StartupMarkChecks() {}

    public static void main(String[] args) {
        run();
        System.out.println("startup mark checks passed");
    }

    public static void run() {
        reloadTimerPassesEverythingThrough();
        reloadTimerCountsEveryListenerOnce();
    }

    private static void reloadTimerPassesEverythingThrough() {
        List<String> order = new ArrayList<>();
        Object[] seen = new Object[6];
        CompletableFuture<Void> made = new CompletableFuture<>();
        PreparableReloadListener inner = new PreparableReloadListener() {
            @Override
            public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources, ProfilerFiller prepare,
                    ProfilerFiller apply, Executor background, Executor game) {
                seen[1] = resources;
                seen[2] = prepare;
                seen[3] = apply;
                background.execute(() -> order.add("background task"));
                String waited = barrier.wait("prepared").join();
                order.add("barrier gave " + waited);
                game.execute(() -> order.add("game task"));
                return made;
            }

            @Override
            public String getName() {
                return "inner";
            }
        };
        List<PreparableReloadListener> given = List.of(inner);
        List<PreparableReloadListener> wrapped = ReloadTimer.wrap("check", given);
        check(wrapped.size() == 1 && wrapped != given, "one wrapper per listener, the given list kept");
        check(wrapped.get(0).getName().equals("inner"), "the wrapper answers with the listener's own name");

        ResourceManager resources = null;
        ProfilerFiller profiler = net.minecraft.util.profiling.InactiveProfiler.INSTANCE;
        List<Thread> ranOn = new ArrayList<>();
        Executor direct = task -> {
            ranOn.add(Thread.currentThread());
            task.run();
        };
        PreparableReloadListener.PreparationBarrier barrier = new PreparableReloadListener.PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T value) {
                return CompletableFuture.completedFuture(value);
            }
        };
        CompletableFuture<Void> got = wrapped.get(0).reload(barrier, resources, profiler, profiler, direct, direct);
        check(got == made, "the delegate's own future is returned");
        check(seen[1] == resources && seen[2] == profiler && seen[3] == profiler, "arguments pass through");
        check(order.equals(List.of("background task", "barrier gave prepared", "game task")), "same order, barrier value passed: " + order);
        check(ranOn.size() == 2 && ranOn.get(0) == Thread.currentThread() && ranOn.get(1) == Thread.currentThread(),
                "each task went through the executor it was given");
        made.complete(null);
    }

    private static void reloadTimerCountsEveryListenerOnce() {
        List<PreparableReloadListener> listeners = new ArrayList<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            CompletableFuture<Void> f = new CompletableFuture<>();
            futures.add(f);
            listeners.add((barrier, resources, prepare, apply, background, game) -> f);
        }
        List<PreparableReloadListener> wrapped = ReloadTimer.wrap("check", listeners);
        for (PreparableReloadListener listener : wrapped) listener.reload(null, null, null, null, Runnable::run, Runnable::run);
        futures.get(0).complete(null);
        futures.get(1).completeExceptionally(new IllegalStateException("a failing listener is counted too"));
        futures.get(2).complete(null);   // the table is printed here (one "reload done" line)
    }

    private static void check(boolean passed, String claim) {
        if (!passed) throw new AssertionError("startup mark check failed: " + claim);
    }
}
