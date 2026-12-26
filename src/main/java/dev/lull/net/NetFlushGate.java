package dev.lull.net;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;

/**
 * NetReactor's flush gate: the last handler of the pipeline, so a flush asked of the channel meets it first. While a
 * batch is being written it holds those flushes back, and each packet of the batch can go through vanilla's own
 * doSendPacket (with every mod's hooks in it) and still leave in one socket write. Event loop only.
 */
public final class NetFlushGate extends ChannelOutboundHandlerAdapter {
    public static final String NAME = "sleepium_flush_gate";
    public boolean hold;

    @Override
    public void flush(ChannelHandlerContext ctx) {
        if (!hold) ctx.flush();
    }
}
