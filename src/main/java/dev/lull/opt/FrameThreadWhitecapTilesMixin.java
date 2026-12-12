package dev.lull.opt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FrameThread: Whitecap's tile upkeep (TileStore.onClientTick: builds, uploads and frees its wave tiles' GL buffers) runs
 * from the client tick, and its first call, RenderSystem.assertOnRenderThread, borrowed the GL context from the frame
 * thread every tick - the frame thread stopped drawing until the main thread's next hand-over (bench 12-09, camera swing:
 * the only borrow site, 4-5 % of the main thread). Here the call goes to the frame thread's next frame instead, through
 * the queue Sleepium's own deferred GL work takes (FrameThread.deferRun): it runs on the thread that draws the tiles, under
 * the cooperative lock, one hand-over later. Skipped there when the level changed meanwhile. Off the frame thread's main
 * thread, or with the context already borrowed, it runs as before.
 */
@Pseudo
@Mixin(targets = "dev.fallingcloud.whitecap.render.TileStore", remap = false)
public abstract class FrameThreadWhitecapTilesMixin {
    @Shadow
    public abstract void onClientTick(ClientLevel level, Vec3 camera);

    @Inject(method = "onClientTick", at = @At("HEAD"), cancellable = true)
    private void sleep$toFrameThread(ClientLevel level, Vec3 camera, CallbackInfo ci) {
        if (!dev.lull.optsupport.FrameThread.onMainThread()) return;
        if (dev.lull.optsupport.FrameThread.deferRun(() -> {
            if (Minecraft.getInstance().level == level) onClientTick(level, camera);
        })) ci.cancel();
    }
}
