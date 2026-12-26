package dev.lull.nat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.ZipException;

/**
 * zlib in Rust (native/src/zlib.rs) for region files and packets. Both directions work on a whole stream: the
 * bytes are copied once into this thread's direct buffer, one call does the work, the result is copied out.
 */
public final class Zlib {
    private static final int CORRUPT = -1, OUTPUT_FULL = -2, TRUNCATED = -3;
    /** Buffers up to this size stay with their thread; larger ones live for one call. */
    private static final int KEPT = 4 << 20;
    /** No chunk inflates to more: a stream that does is damaged or hostile. */
    private static final int LARGEST = 1 << 28;

    private static final ThreadLocal<ByteBuffer[]> BUFFERS = ThreadLocal.withInitial(
            () -> {
                BufferCounts.ZLIB.add(2L << 16);
                return new ByteBuffer[] {ByteBuffer.allocateDirect(1 << 16), ByteBuffer.allocateDirect(1 << 16)};
            });

    private Zlib() {}

    private static native int deflateRaw(ByteBuffer source, int sourceLength, ByteBuffer target, int targetLength);

    private static native int inflateRaw(ByteBuffer source, int sourceLength, ByteBuffer target, int targetLength);

    /** A thread's buffer 0 (input) or 1 (output), at least {@code size} long. */
    private static ByteBuffer buffer(int which, int size) {
        ByteBuffer[] kept = BUFFERS.get();
        if (kept[which].capacity() >= size) return kept[which];
        ByteBuffer larger = ByteBuffer.allocateDirect(Math.max(size, size <= KEPT / 2 ? size * 2 : size));
        if (larger.capacity() <= KEPT) {
            BufferCounts.ZLIB.add(larger.capacity() - kept[which].capacity());
            kept[which] = larger;
        }
        return larger;
    }

    private static ByteBuffer filled(byte[] data, int offset, int length) {
        ByteBuffer input = buffer(0, length);
        input.put(0, data, offset, length);
        return input;
    }

    /** The bound of a zlib stream of {@code length} bytes at any level. */
    static int bound(int length) {
        return length + (length >>> 3) + (length >>> 8) + 128;
    }

    /** Deflates {@code length} bytes at {@code offset} and writes the zlib stream to {@code sink}. */
    public static void deflate(byte[] data, int offset, int length, Sink sink) throws IOException {
        ByteBuffer input = filled(data, offset, length);
        ByteBuffer output = buffer(1, bound(length));
        NativeStats.count(NativeStats.Kernel.DEFLATE);
        int written = deflateRaw(input, length, output, output.capacity());
        if (written < 0) throw new IllegalStateException("native deflate of " + length + " bytes failed: " + written);
        sink.write(output, written);
    }

    /** Where a compressed stream goes; the buffer is the thread's own and is reused by the next call. */
    public interface Sink {
        void write(ByteBuffer compressed, int length) throws IOException;
    }

    /**
     * Inflates into all of {@code target}, as vanilla's packet decoder does with {@code Inflater.inflate(byte[])}:
     * a shorter stream leaves zeros, a longer one is cut.
     */
    public static void inflateInto(byte[] compressed, byte[] target) throws DataFormatException {
        ByteBuffer input = filled(compressed, 0, compressed.length);
        ByteBuffer output = buffer(1, target.length);
        NativeStats.count(NativeStats.Kernel.INFLATE);
        int result = inflateRaw(input, compressed.length, output, target.length);
        if (result == CORRUPT) throw new DataFormatException("damaged zlib stream of " + compressed.length + " bytes");
        // on success the buffer past the result still holds the last call's bytes; the other codes leave it clean
        int filled = result >= 0 ? result : target.length;
        output.get(0, target, 0, filled);
        Arrays.fill(target, filled, target.length, (byte) 0);
    }

    /** A whole stream of unknown inflated size. */
    static byte[] inflate(byte[] compressed) throws IOException {
        ByteBuffer input = filled(compressed, 0, compressed.length);
        int size = (int) Math.min(LARGEST, Math.max(1 << 16, compressed.length * 8L));
        NativeStats.count(NativeStats.Kernel.INFLATE);
        while (true) {
            ByteBuffer output = buffer(1, size);
            int result = inflateRaw(input, compressed.length, output, size);
            if (result >= 0) {
                byte[] plain = new byte[result];
                output.get(0, plain);
                return plain;
            }
            if (result == TRUNCATED) throw new EOFException("Unexpected end of ZLIB input stream");
            if (result != OUTPUT_FULL || size >= LARGEST) {
                throw new ZipException("damaged zlib stream of " + compressed.length + " bytes (" + result + ")");
            }
            size = (int) Math.min(LARGEST, size * 2L);
        }
    }

    /** What {@code DeflaterOutputStream} is to a region file: the stream is compressed when it is closed. */
    public static OutputStream deflating(OutputStream target) {
        return new Deflating(target);
    }

    /** What {@code InflaterInputStream} is to a region file: the source is inflated at the first read. */
    public static InputStream inflating(InputStream source) {
        return new Inflating(source);
    }

    private static final class Deflating extends ByteArrayOutputStream {
        private final OutputStream target;
        private boolean closed;

        Deflating(OutputStream target) {
            super(1 << 16);
            this.target = target;
        }

        @Override
        public synchronized void close() throws IOException {
            if (closed) return;
            closed = true;
            try (OutputStream out = target) {
                deflate(buf, 0, count, (compressed, length) -> {
                    byte[] bytes = new byte[length];
                    compressed.get(0, bytes);
                    out.write(bytes);
                });
            }
        }
    }

    private static final class Inflating extends FilterInputStream {
        private boolean inflated;

        Inflating(InputStream source) {
            super(source);
        }

        private InputStream plain() throws IOException {
            if (!inflated) {
                try (InputStream source = in) {
                    in = new ByteArrayInputStream(inflate(source.readAllBytes()));
                }
                inflated = true;
            }
            return in;
        }

        @Override
        public int read() throws IOException {
            return plain().read();
        }

        @Override
        public int read(byte[] target, int offset, int length) throws IOException {
            return plain().read(target, offset, length);
        }

        @Override
        public long skip(long count) throws IOException {
            return plain().skip(count);
        }

        @Override
        public int available() throws IOException {
            return plain().available();
        }

        @Override
        public boolean markSupported() {
            return false;
        }
    }
}
