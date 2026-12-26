package dev.lull.net;

import dev.lull.nat.NativeCipher;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import javax.crypto.Cipher;
import net.minecraft.network.CipherEncoder;

/** Vanilla's encrypting handler with the work in the native library; still a CipherEncoder for whoever asks. */
public final class NativeCipherEncoder extends CipherEncoder {
    private final NativeCipher stream;

    public NativeCipherEncoder(Cipher unused, NativeCipher stream) {
        super(unused);
        this.stream = stream;
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, ByteBuf message, ByteBuf out) {
        this.stream.process(message, out);
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) throws Exception {
        this.stream.close();
        super.handlerRemoved(ctx);
    }
}
