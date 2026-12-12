package dev.lull.opt;

import dev.lull.merged.alternatecurrent.WireOwner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redstone dust is updated as a whole network at once, with far fewer block updates: large redstone builds lag much
 * less. Signals are the same, but the order of updates differs from vanilla, so a few contraptions that rely on it can
 * behave differently.
 */
@Mixin(RedStoneWireBlock.class)
public abstract class AlternateCurrentWireMixin {
    @Inject(method = "updatePowerStrength", at = @At("HEAD"), cancellable = true)
    private void sleep$noStepwiseUpdate(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level instanceof WireOwner) ci.cancel();
    }

    @Inject(method = "onPlace", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/RedStoneWireBlock;updatePowerStrength(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void sleep$added(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston, CallbackInfo ci) {
        if (level instanceof WireOwner owner) owner.sleep$wires().onWireAdded(pos);
    }

    @Inject(method = "onRemove", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/RedStoneWireBlock;updatePowerStrength(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void sleep$removed(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston, CallbackInfo ci) {
        if (level instanceof WireOwner owner) owner.sleep$wires().onWireRemoved(pos, state);
    }

    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void sleep$changed(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston, CallbackInfo ci) {
        if (level instanceof WireOwner owner && owner.sleep$wires().onWireUpdated(pos)) ci.cancel();
    }
}
