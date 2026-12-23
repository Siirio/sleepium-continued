package dev.lull.nat.zlib.mixin;

import dev.lull.nat.Zlib;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import net.minecraft.network.CompressionDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The inflate of a packet in Rust. Only the two Inflater calls are replaced: vanilla's size checks, errors and
 * buffers stay. One decoder serves one connection on one thread.
 */
@Mixin(CompressionDecoder.class)
public abstract class PacketInflateMixin {
    @Unique private byte[] sleep$compressed;

    @Redirect(method = "decode", at = @At(value = "INVOKE", target = "Ljava/util/zip/Inflater;setInput([B)V", remap = false))
    private void sleep$keepInput(Inflater inflater, byte[] compressed) {
        sleep$compressed = compressed;
    }

    @Redirect(method = "decode", at = @At(value = "INVOKE", target = "Ljava/util/zip/Inflater;inflate([B)I", remap = false))
    private int sleep$nativeInflate(Inflater inflater, byte[] plain) throws DataFormatException {
        Zlib.inflateInto(sleep$compressed, plain);
        sleep$compressed = null;
        return plain.length;
    }
}
