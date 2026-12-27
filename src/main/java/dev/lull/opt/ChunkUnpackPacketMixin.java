package dev.lull.opt;

import dev.lull.optsupport.ChunkUnpack;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ClientboundLevelChunkPacketData.class)
public class ChunkUnpackPacketMixin implements ChunkUnpack.Holder {
    /** written by the network thread, read by the client thread after the packet was handed over */
    @Unique
    private volatile LevelChunkSection[] sleep$decoded;

    @Override
    public LevelChunkSection[] sleep$sections() {
        return this.sleep$decoded;
    }

    @Override
    public void sleep$sections(LevelChunkSection[] sections) {
        this.sleep$decoded = sections;
    }
}
