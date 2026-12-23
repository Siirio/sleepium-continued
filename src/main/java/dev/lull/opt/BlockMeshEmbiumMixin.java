package dev.lull.opt;

import dev.lull.optsupport.BlockMeshMemo;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Embium dispatches off-thread requests back to the render thread before invalidating its section cache. */
@Pseudo
@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class BlockMeshEmbiumMixin {
    @Inject(method = "scheduleRebuild(IIIZ)V", at = @At(value = "INVOKE",
            target = "Lme/jellysquid/mods/sodium/client/world/cloned/ClonedChunkSectionCache;invalidate(III)V"), require = 1)
    private void sleep$mark(int x, int y, int z, boolean important, CallbackInfo ci) {
        BlockMeshMemo.marked(x, y, z);
    }

    @Inject(method = "onSectionRemoved(III)V", at = @At("HEAD"), require = 1)
    private void sleep$remove(int x, int y, int z, CallbackInfo ci) {
        BlockMeshMemo.marked(x, y, z);
    }

    @Inject(method = "destroy()V", at = @At("HEAD"), require = 1)
    private void sleep$clear(CallbackInfo ci) {
        BlockMeshMemo.clearAll();
    }

    @Inject(method = "beginFrame(I)V", at = @At("HEAD"), require = 1)
    private void sleep$frame(int frame, CallbackInfo ci) {
        BlockMeshMemo.frame++;
    }
}
