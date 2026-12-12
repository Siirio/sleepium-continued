package dev.lull.opt;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * C2ME's ENHANCED autosave saved a chunk while it held the lock of its dirty-chunk list, and a save can wait for a chunk
 * load (a block entity's onLoad that touches a neighbour), while the loading threads wait for that same lock to mark
 * chunks unsaved: the server froze. Here the save C2ME starts in its idle step is moved behind the lock's release: the
 * same chunk, picked and removed from the list under the lock exactly as C2ME does, then saved on the same thread
 * before the step returns. Same chunks, same order, one save per level per idle step; the lock is only shorter.
 * Applies to C2ME's own method (runOneChunkAutoSave, which C2ME adds to ChunkMap); without C2ME or in its other autosave
 * modes there is nothing to change.
 */
// priority 1100: after C2ME's 1000, so its added method is there and may be injected into
@Mixin(value = ChunkMap.class, priority = 1100)
public abstract class AutosaveOutsideLockMixin {
    @Shadow
    private boolean saveChunkIfNeeded(ChunkHolder holder) {
        throw new AssertionError();
    }

    /** the holder C2ME asked to save under its lock (server thread only) */
    @Unique
    private ChunkHolder sleep$deferred;

    @Redirect(method = "runOneChunkAutoSave", remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;saveChunkIfNeeded(Lnet/minecraft/server/level/ChunkHolder;)Z", remap = true))
    private boolean sleep$defer(ChunkMap self, ChunkHolder holder) {
        sleep$deferred = holder;
        return false;   // (C2ME drops the result and returns true)
    }

    @Inject(method = "runOneChunkAutoSave", remap = false, require = 0, at = @At("RETURN"))
    private void sleep$saveOutsideLock(CallbackInfoReturnable<Boolean> cir) {
        ChunkHolder h = sleep$deferred;
        if (h == null) return;
        sleep$deferred = null;
        if (dev.lull.optsupport.AutosaveOutsideLock.VERIFY) dev.lull.optsupport.AutosaveOutsideLock.before(this, h);
        boolean saved = saveChunkIfNeeded(h);
        if (dev.lull.optsupport.AutosaveOutsideLock.VERIFY) dev.lull.optsupport.AutosaveOutsideLock.after(h, saved);
    }
}
