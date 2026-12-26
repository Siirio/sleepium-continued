package dev.lull.opt;

import dev.lull.net.CipherKeys;
import java.security.Key;
import javax.crypto.Cipher;
import net.minecraft.util.Crypt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** lab.opt.NativeCipher: the key of each protocol cipher, noted as the game makes it. */
@Mixin(Crypt.class)
public abstract class NativeCipherKeyMixin {
    @Inject(method = "getCipher", at = @At("RETURN"))
    private static void sleep$key(int mode, Key key, CallbackInfoReturnable<Cipher> cir) {
        CipherKeys.put(cir.getReturnValue(), key.getEncoded());
    }
}
