package dev.lull.opt;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.lull.optsupport.ChunkUnpack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public class ChunkUnpackChunkMixin {
    @Inject(method = "replaceWithPacketData", at = @At("HEAD"))
    private void sleep$put(FriendlyByteBuf buffer, CompoundTag heightmaps, java.util.function.Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities,
                           CallbackInfo ci, @Share("unpacked") LocalBooleanRef unpacked) {
        unpacked.set(ChunkUnpack.put(((LevelChunk) (Object) this).getSections()));
    }

    @WrapWithCondition(method = "replaceWithPacketData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;read(Lnet/minecraft/network/FriendlyByteBuf;)V"))
    private boolean sleep$read(LevelChunkSection section, FriendlyByteBuf buffer, @Share("unpacked") LocalBooleanRef unpacked) {
        return !unpacked.get();
    }
}
