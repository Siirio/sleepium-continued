package dev.lull.opt;

import dev.lull.optsupport.ChunkUnpack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ChunkUnpackListenerMixin {
    @Shadow
    private ClientLevel level;

    @Shadow
    public abstract net.minecraft.core.RegistryAccess registryAccess();

    /** the first call is on the network thread, before the packet is rescheduled to the client thread */
    @Inject(method = "handleLevelChunkWithLight", at = @At("HEAD"))
    private void sleep$decode(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        ClientLevel world = this.level;
        if (world == null || Minecraft.getInstance().isSameThread()) return;
        ClientboundLevelChunkPacketData data = packet.getChunkData();
        // getReadBuffer is a new view each time: the client thread's own read is not moved by this one
        ((ChunkUnpack.Holder) data).sleep$sections(ChunkUnpack.decode(data.getReadBuffer(), world.getSectionsCount(), this.registryAccess()));
    }

    @Inject(method = "updateLevelChunk", at = @At("HEAD"))
    private void sleep$begin(int x, int z, ClientboundLevelChunkPacketData data, CallbackInfo ci) {
        ChunkUnpack.applying = ((ChunkUnpack.Holder) data).sleep$sections();
    }

    @Inject(method = "updateLevelChunk", at = @At("RETURN"))
    private void sleep$end(int x, int z, ClientboundLevelChunkPacketData data, CallbackInfo ci) {
        ChunkUnpack.applying = null;
    }
}
