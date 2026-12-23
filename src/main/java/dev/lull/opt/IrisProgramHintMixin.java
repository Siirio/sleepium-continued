package dev.lull.opt;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.lull.optsupport.IrisCaches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Part of IrisProgramBinaryMixin: a program is asked, before its link, to keep a binary that can be read back. */
@Mixin(GlStateManager.class)
public abstract class IrisProgramHintMixin {
    @Inject(method = "glCreateProgram", at = @At("RETURN"))
    private static void sleep$retrievable(CallbackInfoReturnable<Integer> cir) {
        IrisCaches.retrievable(cir.getReturnValueI());
    }
}
