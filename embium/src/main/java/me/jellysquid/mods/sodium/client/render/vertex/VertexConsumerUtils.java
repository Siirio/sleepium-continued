package me.jellysquid.mods.sodium.client.render.vertex;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;

public class VertexConsumerUtils {
    /** The thread whose next conversion is refused, so that the caller's vanilla writing path runs (Sleepium's part drawing). */
    private static Thread refused;

    public static void refuseNextConversion() {
        refused = Thread.currentThread();
    }

    public static void dropRefusal() {
        refused = null;
    }

    /**
     * Attempt to convert a {@link VertexConsumer} into a {@link VertexBufferWriter}. If this fails, return null
     * and log a message.
     * @param consumer the consumer to convert
     * @return a {@link VertexBufferWriter}, or null if the consumer does not support this
     */
    public static VertexBufferWriter convertOrLog(VertexConsumer consumer) {
        if (refused != null && refused == Thread.currentThread()) {
            refused = null;
            return null;
        }

        VertexBufferWriter writer = VertexBufferWriter.tryOf(consumer);

        if (writer == null) {
            VertexConsumerTracker.logBadConsumer(consumer);
        }

        return writer;
    }
}
