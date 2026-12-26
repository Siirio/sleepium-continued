package dev.lull.opt;

import dev.lull.net.ChunkSendState;
import net.minecraft.network.protocol.game.ServerboundClientInformationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** lab.opt.SendOrder: the player's part - the client's render distance and the chunks it holds. */
@Mixin(ServerPlayer.class)
public abstract class SendOrderPlayerMixin implements ChunkSendState.Holder {
    @Unique private final ChunkSendState sleep$chunks = new ChunkSendState();

    @Override
    public ChunkSendState sleep$chunkSend() {
        return this.sleep$chunks;
    }

    @Inject(method = "updateOptions", at = @At("TAIL"))
    private void sleep$distance(ServerboundClientInformationPacket packet, CallbackInfo ci) {
        if (this.sleep$chunks.clientViewDistance == packet.viewDistance()) return;
        this.sleep$chunks.clientViewDistance = packet.viewDistance();
        ServerPlayer self = (ServerPlayer) (Object) this;
        ((ChunkSendState.Map) self.serverLevel().getChunkSource().chunkMap).sleep$retrack(self);
    }

    @Inject(method = "untrackChunk", at = @At("HEAD"))
    private void sleep$forgotten(ChunkPos pos, CallbackInfo ci) {
        this.sleep$chunks.sent.remove(pos.toLong());
    }
}
