package dev.lull.net;

import dev.lull.nat.NativeCipher;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import javax.crypto.Cipher;
import net.minecraft.network.CipherDecoder;

/** Vanilla's decrypting handler with the work in the native library; still a CipherDecoder for whoever asks. */
public final class NativeCipherDecoder extends CipherDecoder {
    private final NativeCipher stream;

    public NativeCipherDecoder(Cipher unused, NativeCipher stream) {
        super(unused);
        this.stream = stream;
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        int length = in.readableBytes();
        ByteBuf plain = ctx.alloc().directBuffer(length);
        boolean done = false;
        try {
            this.stream.process(in, plain);
            done = true;
        } finally {
            if (!done) plain.release();
        }
        out.add(plain);
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) throws Exception {
        this.stream.close();
        super.handlerRemoved(ctx);
    }
}
