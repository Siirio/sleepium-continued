package dev.lull.opt;

import dev.lull.nat.NativeCipher;
import dev.lull.net.CipherKeys;
import dev.lull.net.NativeCipherDecoder;
import dev.lull.net.NativeCipherEncoder;
import javax.crypto.Cipher;
import net.minecraft.network.CipherDecoder;
import net.minecraft.network.CipherEncoder;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * lab.opt.NativeCipher: an online-mode connection's cipher handlers work in the native library (dev/lull/nat/NativeCipher),
 * with the bytes Java's cipher gives. Without the library, AES instructions or the key, vanilla's handlers are made.
 */
@Mixin(Connection.class)
public abstract class NativeCipherMixin {
    @Redirect(method = "setEncryptionKey", at = @At(value = "NEW", target = "(Ljavax/crypto/Cipher;)Lnet/minecraft/network/CipherDecoder;"))
    private CipherDecoder sleep$decoder(Cipher cipher) {
        NativeCipher stream = NativeCipher.open(CipherKeys.take(cipher), true);
        return stream == null ? new CipherDecoder(cipher) : new NativeCipherDecoder(cipher, stream);
    }

    @Redirect(method = "setEncryptionKey", at = @At(value = "NEW", target = "(Ljavax/crypto/Cipher;)Lnet/minecraft/network/CipherEncoder;"))
    private CipherEncoder sleep$encoder(Cipher cipher) {
        NativeCipher stream = NativeCipher.open(CipherKeys.take(cipher), false);
        return stream == null ? new CipherEncoder(cipher) : new NativeCipherEncoder(cipher, stream);
    }
}
