package dev.lull.opt;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.Varint21FrameDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * lab.opt.FrameSplitter: an incoming frame is handed on as a slice of the received bytes, not as a copy. The next
 * handler releases it as it released the copy; netty's cumulator copies before it writes into a buffer still referenced.
 */
@Mixin(Varint21FrameDecoder.class)
public abstract class FrameSplitterMixin {
    @Redirect(method = "decode", remap = false,
            at = @At(value = "INVOKE", target = "Lio/netty/buffer/ByteBuf;readBytes(I)Lio/netty/buffer/ByteBuf;", remap = false))
    private ByteBuf sleep$slice(ByteBuf in, int length) {
        return in.readRetainedSlice(length);
    }
}
