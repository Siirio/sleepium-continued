package dev.lull.nat;

import java.nio.ByteBuffer;

/**
 * The renderer's chunk section walk in Rust, over the buffers of Embium's {@code GridWalk}. Called only when the hook is
 * installed, which needs the loaded library (NativeMixinPlugin): no check per call.
 */
public final class SectionWalk {
    private SectionWalk() {}

    /** The queue's length. The buffers are Embium's own, sized for the frame; the kernel trusts them. */
    public static int walk(ByteBuffer frame, ByteBuffer cells, ByteBuffer queue) {
        NativeStats.count((frame.getInt(8) & 4) != 0 ? NativeStats.Kernel.SHADOW_WALK : NativeStats.Kernel.SECTION_WALK);
        return Natives.sectionWalk(frame, cells, queue);
    }
}
