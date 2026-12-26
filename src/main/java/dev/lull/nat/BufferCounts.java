package dev.lull.nat;

import java.util.concurrent.atomic.LongAdder;

/**
 * Off-heap bytes our long-lived buffers have grown to, shown in the [sleep/native] line: what has to be known before any
 * of them is capped or trimmed. A thread that ends is not subtracted. No class of its own owner is touched from here
 * (ChunkMultiDraw needs LWJGL, which a dedicated server lacks).
 */
public final class BufferCounts {
    public static final LongAdder ZLIB = new LongAdder(), MULTIDRAW = new LongAdder();

    private BufferCounts() {}
}
