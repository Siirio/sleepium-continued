package dev.lull.opt;

import com.mojang.blaze3d.vertex.BufferUploader;
import dev.lull.merged.hudbatch.HudBatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** something drawn at once while elements are held: those go out first, so the order on screen stays */
@Mixin(BufferUploader.class)
public abstract class HudBatchUploaderMixin {
    @Inject(method = {"draw", "_drawWithShader"}, at = @At("HEAD"))
    private static void sleep$flushHeld(CallbackInfo ci) {
        HudBatching.flush();
    }
}
