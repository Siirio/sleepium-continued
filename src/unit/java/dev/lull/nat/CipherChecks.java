package dev.lull.nat;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.SplittableRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** The native protocol cipher against javax.crypto, as one stream cut into pieces of random lengths. */
public final class CipherChecks {
    private CipherChecks() {}

    public static void run() {
        if (NativeLoader.hardwareProblem() != null || !NativeLoader.available()) {
            System.out.println("cipher checks skipped: no native library here");
            return;
        }
        try {
            SplittableRandom random = new SplittableRandom(7);
            for (int round = 0; round < 50; round++) {
                byte[] key = bytes(random, 16);
                stream(random, key, Cipher.ENCRYPT_MODE);
                stream(random, key, Cipher.DECRYPT_MODE);
            }
        } catch (GeneralSecurityException e) {
            throw new AssertionError(e);
        }
    }

    private static void stream(SplittableRandom random, byte[] key, int mode) throws GeneralSecurityException {
        Cipher java = Cipher.getInstance("AES/CFB8/NoPadding");
        java.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(key));
        try (NativeCipher ours = NativeCipher.open(key, mode == Cipher.DECRYPT_MODE)) {
            if (ours == null) throw new AssertionError("the native cipher did not open");
            for (int piece = 0; piece < 20; piece++) {
                byte[] in = bytes(random, 1 + random.nextInt(3000)), out = new byte[in.length];
                ByteBuffer data = ByteBuffer.allocateDirect(in.length).put(0, in);
                ours.process(data, in.length);
                data.get(0, out);
                if (!Arrays.equals(out, java.update(in))) throw new AssertionError("native cipher differs from Java, mode " + mode + ", " + in.length + " bytes");
            }
        }
    }

    private static byte[] bytes(SplittableRandom random, int length) {
        byte[] out = new byte[length];
        for (int i = 0; i < length; i++) out[i] = (byte) random.nextInt();
        return out;
    }
}
