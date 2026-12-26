package dev.lull.net;

import java.util.Map;
import java.util.WeakHashMap;
import javax.crypto.Cipher;

/** The key of each protocol cipher the game made, until its handler takes it (a Cipher does not give its key back). */
public final class CipherKeys {
    private static final Map<Cipher, byte[]> KEYS = new WeakHashMap<>();

    private CipherKeys() {}

    public static synchronized void put(Cipher cipher, byte[] key) {
        KEYS.put(cipher, key);
    }

    /** the key, or null for a cipher some other code made */
    public static synchronized byte[] take(Cipher cipher) {
        return KEYS.remove(cipher);
    }
}
