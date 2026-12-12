package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NoSpawnChunksServerMixin for a moved spawn point. */
@Mixin(ServerLevel.class)
public abstract class NoSpawnChunksLevelMixin {
    @WrapOperation(method = "setDefaultSpawnPos", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;addRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"))
    private void sleep$noTicket(ServerChunkCache chunks, TicketType<?> type, ChunkPos pos, int distance, Object value,
                                Operation<Void> original) {}
}
