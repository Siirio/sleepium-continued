package dev.lull.startup;

import io.netty.channel.DefaultChannelId;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Netty's first channel id asks Windows for every network interface (its class initialiser looks for a MAC address),
 * seconds on some machines, on whichever thread opens the first connection: at world join, the render thread. Made here
 * once on a thread of its own at start; a connection that comes earlier waits only for what is left.
 */
public final class ChannelIdWarmup {
    private static final AtomicBoolean STARTED = new AtomicBoolean();

    private ChannelIdWarmup() {}

    /** the thread doing the work on the first call, empty afterwards */
    public static Optional<Thread> start() {
        if (!STARTED.compareAndSet(false, true)) return Optional.empty();
        Thread thread = new Thread(DefaultChannelId::newInstance, "sleep-channel-id-warmup");
        thread.setDaemon(true);
        thread.start();
        return Optional.of(thread);
    }
}
