package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Whitecap keeps the water columns it scanned, but not a chunk that is not loaded yet or still dark (no light yet): every
 * tile build in a frame scans such a chunk again (its 5x5 chunk window per tile overlaps the next tile's). Here those two
 * answers are remembered for the rest of the same frame step (TileStore.onFrame: WhitecapColumnMemoFrameMixin) on the
 * thread that runs it, and forgotten when it ends; the next frame asks again as before. Inside that step nothing loads a
 * chunk or lights one on that thread; while Sleepium's client light job runs on its worker, dark answers are not kept.
 */
@Pseudo
@Mixin(targets = "dev.fallingcloud.whitecap.field.WhitecapField", remap = false)
public abstract class WhitecapColumnMemoMixin {
    @Inject(method = "chunk", at = @At("HEAD"), cancellable = true)
    private void sleep$remembered(net.minecraft.client.multiplayer.ClientLevel level, int cx, int cz, CallbackInfoReturnable<Object> cir) {
        dev.lull.optsupport.WhitecapColumnMemo.head(cx, cz, cir);
    }

    @Inject(method = "chunk", at = @At("RETURN"))
    private void sleep$remember(net.minecraft.client.multiplayer.ClientLevel level, int cx, int cz, CallbackInfoReturnable<Object> cir) {
        dev.lull.optsupport.WhitecapColumnMemo.ret(cx, cz, cir.getReturnValue());
    }
}
