package dev.lull.nat;

import java.nio.ByteBuffer;

/** The entries of the library built from native/. Call them only after {@link NativeLoader#available()}. */
final class Natives {
    private Natives() {}

    static native long selfTest();

    /** 0 when the self-test passes, else why not (native/src/selftest.rs). For the error message only. */
    static native int selfTestDetail();

    /** 0 when {@code io} is filled; the buffers are trusted, a bad program or short array is a bug. Layouts: {@link NoisePrograms} and {@link NoiseBatch}. */
    static native int noiseBlended(ByteBuffer program, ByteBuffer io, int count);

    static native int noiseNormal(ByteBuffer program, ByteBuffer io, int count);

    /** 0 when the column's results are in {@code io}. Layout: {@link DensityColumn}, native/src/density.rs. */
    static native int densityColumn(ByteBuffer program, int instructions, ByteBuffer io, int scalars, int inputs,
            int count, int x, int y0, int step, int z);

    /** Where a direct buffer's bytes are, for a program that points into another. */
    static native long address(ByteBuffer buffer);

    /** The queue's length. Layouts: Embium's {@code GridWalk}. */
    static native int sectionWalk(ByteBuffer frame, ByteBuffer cells, ByteBuffer queue);
}
