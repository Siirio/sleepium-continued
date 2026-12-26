package dev.lull.opt;

import dev.lull.net.ChunkSendState;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * lab.opt.SendOrder: chunks go to a client once, nearest first, and only as far as it renders. Vanilla (vanilla clients
 * included) is told nothing new: the same chunk and forget packets, fewer of them and in another order. Three parts:
 * the chunks a move or a join brings are collected and sent sorted by distance; a chunk is in a client's range by the
 * smaller of the server's and the client's distance; the holder's queued send of a chunk the player already got while
 * tracking is dropped. Server thread only.
 */
@Mixin(ChunkMap.class)
public abstract class SendOrderMapMixin implements ChunkSendState.Map {
    @Shadow int viewDistance;
    @Shadow @Final ServerLevel level;

    @Shadow
    protected abstract void updateChunkTracking(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
            boolean wasLoaded, boolean load);

    @Shadow
    @Nullable
    protected abstract ChunkHolder getVisibleChunkIfPresent(long pos);

    /** the player whose sends are being collected, and the chunks */
    @Unique private ServerPlayer sleep$collecting;
    @Unique private final LongArrayList sleep$queued = new LongArrayList();
    /** the next playerLoadedChunk comes from updateChunkTracking */
    @Unique private boolean sleep$tracking;

    @Unique
    private boolean sleep$inRange(ServerPlayer player, int x, int z) {
        SectionPos at = player.getLastSectionPos();
        return ChunkMap.isChunkInRange(x, z, at.x(), at.z(), ((ChunkSendState.Holder) player).sleep$chunkSend().viewDistance(this.viewDistance));
    }

    /** "load" means the chunk is in the server's range: what the client should have is decided here */
    @Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
    private void sleep$decide(ServerPlayer player, ChunkPos pos, MutableObject<ClientboundLevelChunkWithLightPacket> packet,
            boolean wasLoaded, boolean load, CallbackInfo ci) {
        if (!load || player.level() != this.level) return;
        long key = pos.toLong();
        boolean want = sleep$inRange(player, pos.x, pos.z);
        boolean has = ((ChunkSendState.Holder) player).sleep$chunkSend().sent.containsKey(key);
        if (want && has) return;   // nothing to do in vanilla either, or a mod asking for a resend
        if (want) {
            if (this.sleep$collecting == player) {
                this.sleep$queued.add(key);
            } else if (!wasLoaded) {
                return;   // vanilla sends it
            } else {
                this.updateChunkTracking(player, pos, packet, false, true);   // came into the client's distance
            }
        } else if (has) {
            this.updateChunkTracking(player, pos, packet, true, false);   // left the client's distance
        }
        ci.cancel();
    }

    @Inject(method = "updateChunkTracking", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ChunkMap;playerLoadedChunk(Lnet/minecraft/server/level/ServerPlayer;Lorg/apache/commons/lang3/mutable/MutableObject;Lnet/minecraft/world/level/chunk/LevelChunk;)V"))
    private void sleep$fromTracking(CallbackInfo ci) {
        this.sleep$tracking = true;
    }

    @Inject(method = "playerLoadedChunk", at = @At("HEAD"), cancellable = true)
    private void sleep$once(ServerPlayer player, MutableObject<ClientboundLevelChunkWithLightPacket> packet, LevelChunk chunk, CallbackInfo ci) {
        boolean tracking = this.sleep$tracking;
        this.sleep$tracking = false;
        ChunkPos pos = chunk.getPos();
        if (!sleep$inRange(player, pos.x, pos.z)) {   // ticking now, but beyond what this client renders
            ci.cancel();
            return;
        }
        long key = pos.toLong();
        ChunkHolder holder = this.getVisibleChunkIfPresent(key);
        Object promotion = holder == null ? null : holder.getTickingChunkFuture();
        var sent = ((ChunkSendState.Holder) player).sleep$chunkSend().sent;
        ChunkSendState.Sent before = sent.get(key);
        int now = this.level.getServer().getTickCount();
        if (!tracking && before != null && before.dropRepeat(promotion, chunk, now)) {
            ci.cancel();
            return;
        }
        sent.put(key, new ChunkSendState.Sent(promotion, chunk, tracking, now));
    }

    /** joining or leaving a level: the client holds nothing of it */
    @Inject(method = "updatePlayerStatus", at = @At("HEAD"))
    private void sleep$status(ServerPlayer player, boolean track, CallbackInfo ci) {
        ((ChunkSendState.Holder) player).sleep$chunkSend().sent.clear();
        sleep$collect(player);
    }

    @Inject(method = "updatePlayerStatus", at = @At("RETURN"))
    private void sleep$statusEnd(ServerPlayer player, boolean track, CallbackInfo ci) {
        sleep$send(player);
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void sleep$move(ServerPlayer player, CallbackInfo ci) {
        sleep$collect(player);
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void sleep$moveEnd(ServerPlayer player, CallbackInfo ci) {
        sleep$send(player);
    }

    @Override
    public void sleep$retrack(ServerPlayer player) {
        if (!this.level.players().contains(player)) return;
        SectionPos at = player.getLastSectionPos();
        sleep$collect(player);
        for (int x = at.x() - this.viewDistance - 1; x <= at.x() + this.viewDistance + 1; x++)
            for (int z = at.z() - this.viewDistance - 1; z <= at.z() + this.viewDistance + 1; z++)
                if (ChunkMap.isChunkInRange(x, z, at.x(), at.z(), this.viewDistance))
                    this.updateChunkTracking(player, new ChunkPos(x, z), new MutableObject<>(), true, true);
        sleep$send(player);
    }

    /**
     * Light updates go to the players at whose edge of view the chunk is: for a client that renders less than the server
     * sends, that edge is its own.
     */
    @Inject(method = "getPlayers", at = @At("RETURN"), cancellable = true)
    private void sleep$clientEdge(ChunkPos pos, boolean boundaryOnly, CallbackInfoReturnable<List<ServerPlayer>> cir) {
        if (!boundaryOnly) return;
        List<ServerPlayer> out = null;
        for (ServerPlayer player : this.level.players()) {
            int d = ((ChunkSendState.Holder) player).sleep$chunkSend().viewDistance(this.viewDistance);
            if (d >= this.viewDistance) continue;
            SectionPos at = player.getLastSectionPos();
            if (!ChunkMap.isChunkInRange(pos.x, pos.z, at.x(), at.z(), d) || cir.getReturnValue().contains(player)) continue;
            if (ChunkMap.isChunkInRange(pos.x + 1, pos.z + 1, at.x(), at.z(), d) && ChunkMap.isChunkInRange(pos.x - 1, pos.z + 1, at.x(), at.z(), d)
                    && ChunkMap.isChunkInRange(pos.x + 1, pos.z - 1, at.x(), at.z(), d) && ChunkMap.isChunkInRange(pos.x - 1, pos.z - 1, at.x(), at.z(), d)) continue;
            if (out == null) out = new ArrayList<>(cir.getReturnValue());
            out.add(player);
        }
        if (out != null) cir.setReturnValue(out);
    }

    @Unique
    private void sleep$collect(ServerPlayer player) {
        this.sleep$queued.clear();
        this.sleep$collecting = player;
    }

    /** the collected chunks, nearest to the player first */
    @Unique
    private void sleep$send(ServerPlayer player) {
        this.sleep$collecting = null;
        if (this.sleep$queued.isEmpty()) return;
        long[] keys = this.sleep$queued.toLongArray();
        this.sleep$queued.clear();
        SectionPos at = player.getLastSectionPos();
        it.unimi.dsi.fastutil.longs.LongArrays.quickSort(keys, 0, keys.length, (a, b) -> Long.compare(sleep$distance(a, at), sleep$distance(b, at)));
        for (long key : keys) this.updateChunkTracking(player, new ChunkPos(key), new MutableObject<>(), false, true);
    }

    @Unique
    private static long sleep$distance(long key, SectionPos at) {
        long x = ChunkPos.getX(key) - at.x(), z = ChunkPos.getZ(key) - at.z();
        return x * x + z * z;
    }
}
