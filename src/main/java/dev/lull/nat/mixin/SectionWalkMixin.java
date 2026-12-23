package dev.lull.nat.mixin;

import dev.lull.nat.SectionWalk;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands Embium's section walk to Rust. Without that class (another renderer, an older Embium) nothing happens. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.occlusion.GridWalk", remap = false)
public abstract class SectionWalkMixin {
    @Inject(method = "kernel", at = @At("HEAD"), cancellable = true, remap = false)
    private static void sleep$rustWalk(ByteBuffer frame, ByteBuffer cells, ByteBuffer queue,
            CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(SectionWalk.walk(frame, cells, queue));
    }
}
