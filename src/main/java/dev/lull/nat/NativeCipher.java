package dev.lull.nat;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.SplittableRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * One direction of the protocol encryption (AES-128/CFB8, the IV being the key, as the game sets it up) in the native
 * library (native/src/cipher.rs, the processor's AES instructions). One thread at a time; closed with its handler.
 */
public final class NativeCipher implements AutoCloseable {
    private long handle;

    private NativeCipher(long handle) {
        this.handle = handle;
    }

    private static native long newCipher(ByteBuffer key, boolean decrypt);

    private static native int process(long handle, ByteBuffer data, int length);

    private static native void freeCipher(long handle);

    /** a stream for a 16-byte key, or null: Java's cipher then does the work */
    public static NativeCipher open(byte[] key, boolean decrypt) {
        if (key == null || key.length != 16 || !Check.PASSED) return null;
        return create(key, decrypt);
    }

    /** {@link #open} without the check of the library against Java (the check itself, and tests) */
    static NativeCipher create(byte[] key, boolean decrypt) {
        ByteBuffer direct = ByteBuffer.allocateDirect(16).put(0, key, 0, 16);
        long handle = newCipher(direct, decrypt);
        direct.put(0, new byte[16]);
        return handle == 0 ? null : new NativeCipher(handle);
    }

    /** encrypts or decrypts the first {@code length} bytes of a direct buffer in place */
    void process(ByteBuffer data, int length) {
        if (this.handle == 0 || process(this.handle, data, length) != 0) throw new IllegalStateException("native cipher failed on " + length + " bytes");
    }

    /** the readable bytes of {@code in}, ciphered, appended to {@code out} */
    public void process(ByteBuf in, ByteBuf out) {
        int length = in.readableBytes();
        if (length == 0) return;
        ByteBuf work = out.isDirect() && out.nioBufferCount() == 1 ? out : ByteBufAllocator.DEFAULT.directBuffer(length);
        try {
            work.ensureWritable(length);
            int start = work.writerIndex();
            work.writeBytes(in);
            process(work.nioBuffer(start, length), length);
            if (work != out) out.writeBytes(work, start, length);
        } finally {
            if (work != out) work.release();
        }
    }

    @Override
    public void close() {
        if (this.handle != 0) freeCipher(this.handle);
        this.handle = 0;
    }

    /** once: the library is there, the processor has AES, and it gives Java's bytes */
    private static final class Check {
        static final boolean PASSED = run();

        private static boolean run() {
            if (NativeLoader.hardwareProblem() != null || !NativeLoader.available()) return false;
            SplittableRandom random = new SplittableRandom(0x5EED);
            byte[] key = new byte[16], plain = new byte[1021];
            for (int i = 0; i < key.length; i++) key[i] = (byte) random.nextInt();
            for (int i = 0; i < plain.length; i++) plain[i] = (byte) random.nextInt();
            try {
                Cipher java = Cipher.getInstance("AES/CFB8/NoPadding");
                java.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(key));
                byte[] expected = java.update(plain);
                return agrees(key, false, plain, expected) && agrees(key, true, expected, plain);
            } catch (GeneralSecurityException e) {
                return false;
            }
        }

        private static boolean agrees(byte[] key, boolean decrypt, byte[] in, byte[] expected) {
            try (NativeCipher stream = create(key, decrypt)) {
                if (stream == null) return false;
                ByteBuffer data = ByteBuffer.allocateDirect(in.length).put(0, in);
                stream.process(data, in.length);
                byte[] out = new byte[in.length];
                data.get(0, out);
                return Arrays.equals(out, expected);
            }
        }
    }
}
