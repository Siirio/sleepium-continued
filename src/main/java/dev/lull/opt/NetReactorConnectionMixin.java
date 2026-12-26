package dev.lull.opt;

import dev.lull.net.NetFlushGate;
import dev.lull.net.NetReactor;
import io.netty.channel.Channel;
import java.util.ArrayList;
import javax.annotation.Nullable;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NetReactor: a server connection in the PLAY protocol batches the server thread's sends (see NetReactor). Two lists
 * swap between the filler and the netty drain task, so a steady stream allocates nothing per packet (vanilla allocates a
 * task lambda per packet).
 * <p>
 * 1.20.1: the protocol is not switched by the listener (1.21.1's setupOutboundProtocol) but per packet - sendPacket
 * compares the packet's protocol with the channel's and doSendPacket switches on the event loop - and every write is a
 * writeAndFlush. So a packet is batched when it and the channel are both in PLAY on the server's side; any other packet
 * first schedules the pending batch (it cannot overtake it) and then goes as in vanilla.
 * <p>
 * Nothing is overwritten, so this stands beside Fabric API and other mods hooking Connection: the hook into sendPacket
 * comes after its packet count (their "packet sent" hooks have run), and the drain calls vanilla's own doSendPacket per
 * packet with a {@link NetFlushGate} holding its flushes, then flushes once.
 */
@Mixin(Connection.class)
public abstract class NetReactorConnectionMixin implements NetReactor.Batched {
    @Shadow private Channel channel;

    @Shadow
    private void doSendPacket(Packet<?> packet, @Nullable PacketSendListener sendListener, ConnectionProtocol newProtocol, ConnectionProtocol currentProtocol) {
        throw new AssertionError();
    }

    @Shadow
    private ConnectionProtocol getCurrentProtocol() {
        throw new AssertionError();
    }

    @Shadow
    public abstract PacketFlow getSending();

    @Unique private final Object sleep$lock = new Object();
    @Unique private ArrayList<Object> sleep$filling = new ArrayList<>(64);
    @Unique private ArrayList<Object> sleep$draining = new ArrayList<>(64);
    /** a drain task is queued on the event loop; dirty: on the server thread's list of connections to flush */
    @Unique private boolean sleep$scheduled, sleep$dirty;
    @Unique private final Runnable sleep$drainTask = this::sleep$drain;
    @Unique private final NetFlushGate sleep$gate = new NetFlushGate();

    /**
     * A send from off the event loop, before vanilla hands it to netty: taken into the batch (cancelled here), or left
     * to vanilla behind a scheduled batch.
     */
    @Inject(method = "sendPacket", cancellable = true, require = 0,   // (another mod on that call: no batching, no load error)
            at = @At(value = "INVOKE", target = "Lio/netty/channel/Channel;eventLoop()Lio/netty/channel/EventLoop;", ordinal = 0, remap = false))
    private void sleep$batch(Packet<?> packet, @Nullable PacketSendListener sendListener, CallbackInfo ci) {
        if (this.getSending() != PacketFlow.CLIENTBOUND || this.channel.eventLoop().inEventLoop()) return;
        if (ConnectionProtocol.getProtocolForPacket(packet) != ConnectionProtocol.PLAY || this.getCurrentProtocol() != ConnectionProtocol.PLAY) {
            this.sleep$flush();   // a packet of another protocol (a switch): what is batched leaves before it
            return;
        }
        if (NetReactor.batching()) {
            boolean full, mark;
            synchronized (this.sleep$lock) {
                this.sleep$filling.add(sendListener == null ? packet : new NetReactor.WithListener(packet, sendListener));
                full = !NetReactor.flushLater && this.sleep$filling.size() >= NetReactor.MAX_BATCH && !this.sleep$scheduled;
                mark = !this.sleep$dirty;
                this.sleep$dirty = true;
            }
            NetReactor.BATCHED.increment();
            if (full) {
                NetReactor.EARLY.increment();
                this.sleep$flush();
            } else if (mark) {
                NetReactor.markDirty(this);
            }
            ci.cancel();
            return;
        }
        // another thread: behind a pending batch (never ahead of it), else straight to netty as in vanilla
        boolean joined;
        synchronized (this.sleep$lock) {
            joined = !this.sleep$filling.isEmpty() || this.sleep$scheduled;
            if (joined) this.sleep$filling.add(sendListener == null ? packet : new NetReactor.WithListener(packet, sendListener));
        }
        if (joined) {
            NetReactor.OTHER_THREAD.increment();
            NetReactor.BATCHED.increment();
            this.sleep$flush();
            ci.cancel();
        }
    }

    @Override
    public void sleep$flush() {
        synchronized (this.sleep$lock) {
            this.sleep$dirty = false;
            if (this.sleep$filling.isEmpty() || this.sleep$scheduled) return;
            this.sleep$scheduled = true;
        }
        NetReactor.DRAINS.increment();
        this.channel.eventLoop().execute(this.sleep$drainTask);
    }

    /** event loop: write the whole batch, flush once */
    @Unique
    private void sleep$drain() {
        ArrayList<Object> list;
        synchronized (this.sleep$lock) {
            list = this.sleep$filling;
            this.sleep$filling = this.sleep$draining;
            this.sleep$draining = list;
            this.sleep$scheduled = false;
        }
        Channel ch = this.channel;
        if (ch.pipeline().context(this.sleep$gate) == null) ch.pipeline().addLast(NetFlushGate.NAME, this.sleep$gate);
        this.sleep$gate.hold = true;
        try {
            for (int i = 0, n = list.size(); i < n; i++) {
                Object o = list.get(i);
                try {   // vanilla runs each send as its own task: a hook that throws on one packet loses that one only
                    if (o instanceof NetReactor.WithListener w) this.doSendPacket(w.packet(), w.listener(), ConnectionProtocol.PLAY, ConnectionProtocol.PLAY);
                    else this.doSendPacket((Packet<?>) o, null, ConnectionProtocol.PLAY, ConnectionProtocol.PLAY);
                } catch (RuntimeException e) {
                    com.mojang.logging.LogUtils.getLogger().error("[sleep/net] a packet could not be sent: {}", o.getClass().getName(), e);
                }
            }
        } finally {
            this.sleep$gate.hold = false;
            list.clear();
            ch.flush();
        }
    }

    /** the connection's tick (it flushes the channel itself) is a flush point (1.20.1 has no flushChannel) */
    @Inject(method = "tick", at = @At("HEAD"))
    private void sleep$tick(CallbackInfo ci) {
        if (NetReactor.flushLater && NetReactor.batching()) return;   // inside the tick: the tick's end flushes (NetReactor.flushLater)
        this.sleep$flush();
    }

    @Inject(method = "disconnect", at = @At("HEAD"))
    private void sleep$disconnect(Component message, CallbackInfo ci) {
        this.sleep$flush();
    }
}
