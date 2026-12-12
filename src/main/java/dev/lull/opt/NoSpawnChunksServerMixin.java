package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No spawn chunks: a world opens without first loading the area around its spawn. (After Ksyxis by VidTu, MIT.) */
@Mixin(MinecraftServer.class)
public abstract class NoSpawnChunksServerMixin {
    @WrapOperation(method = "prepareLevels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;addRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"))
    private void sleep$noTicket(ServerChunkCache chunks, TicketType<?> type, ChunkPos pos, int distance, Object value,
                                Operation<Void> original) {}

    // nothing to wait for without the ticket
    @WrapOperation(method = "prepareLevels", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerChunkCache;getTickingGenerated()I"))
    private int sleep$ready(ServerChunkCache chunks, Operation<Integer> original) {
        return 441;
    }
}
