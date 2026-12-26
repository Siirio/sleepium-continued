package dev.lull.net;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/** SendOrder: what one player's client holds and how far it sees. Server thread only; lives with the player. */
public final class ChunkSendState {
    /** the chunks sent and not yet forgotten */
    public final Long2ObjectOpenHashMap<Sent> sent = new Long2ObjectOpenHashMap<>();
    /** the client's render distance, 0 before it told */
    public int clientViewDistance;

    /** the server's view distance, cut to what the client asked for */
    public int viewDistance(int server) {
        return this.clientViewDistance <= 0 ? server : Math.min(server, Math.max(2, this.clientViewDistance));
    }

    public static final class Sent {
        /** the chunk holder's ticking future at the send: another one means the chunk stopped ticking and came back */
        final Object promotion;
        final Object chunk;
        /** sent while tracking: the holder's own send of this promotion may still be queued, and is dropped once */
        boolean repeatDue;
        /** the server tick of the send: a queued send runs at once, a later call is someone asking for a resend */
        private final int tick;

        public Sent(Object promotion, Object chunk, boolean repeatDue, int tick) {
            this.tick = tick;
            this.promotion = promotion;
            this.chunk = chunk;
            this.repeatDue = repeatDue;
        }

        /** true once for the queued send of the same chunk of the same promotion */
        public boolean dropRepeat(Object promotion, Object chunk, int now) {
            if (!this.repeatDue || now - this.tick > 2 || this.promotion != promotion || this.chunk != chunk) return false;
            this.repeatDue = false;
            return true;
        }
    }

    public interface Holder {
        ChunkSendState sleep$chunkSend();
    }

    /** the chunk map's part */
    public interface Map {
        /** send what came into the client's distance, forget what left it */
        void sleep$retrack(net.minecraft.server.level.ServerPlayer player);
    }
}
