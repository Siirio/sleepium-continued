package dev.lull.opt;

import dev.lull.optsupport.LabPools;
import me.jellysquid.mods.sodium.client.render.chunk.compile.executor.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * One scheduler for the client's two heavy loads: Embium's mesh builds run on the game's worker pool (where the server
 * generates chunks), not on threads of their own, so either side takes every worker while the other has nothing.
 */
@Pseudo
@Mixin(value = ChunkBuilder.class, remap = false)
public abstract class SharedMeshWorkersMixin {
    @Inject(method = "sharedWorkers", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sleep$gameWorkers(CallbackInfoReturnable<ChunkBuilder.SharedWorkers> cir) {
        ChunkBuilder.SharedWorkers workers = LabPools.meshWorkers();
        if (workers != null) cir.setReturnValue(workers);
    }
}
