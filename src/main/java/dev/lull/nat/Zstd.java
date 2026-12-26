package dev.lull.nat;

import java.nio.ByteBuffer;

/**
 * The native zstd streams of {@code dev.lull.net}: one per direction of a connection, used by one thread, freed with the
 * connection. Buffers are direct; a call takes them from their start.
 */
public final class Zstd {
    private Zstd() {}

    /** false on a computer the library is not built for; the self-test ran when it was loaded */
    public static boolean available() {
        return NativeLoader.hardwareProblem() == null && NativeLoader.available();
    }

    public static native long newCompressor(int level);

    /** one flushed block of the stream: its length, or -1 when it failed (the stream is then lost) */
    public static native int compress(long handle, ByteBuffer source, int sourceLength, ByteBuffer target, int targetLength);

    public static native void freeCompressor(long handle);

    public static native long newDecompressor();

    /** fills exactly {@code targetLength} bytes from one block, or -1 */
    public static native int decompress(long handle, ByteBuffer source, int sourceLength, ByteBuffer target, int targetLength);

    public static native void freeDecompressor(long handle);
}
