package dev.lull.opt;

import dev.lull.optsupport.IrisCaches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emberlens preprocesses every program of a shader pack with JCPP at each pack load: the same text in, the same text
 * out, and the stutter log shows single frames of 13.5 s inside it. The result of a (source, defines) pair is kept on
 * disk and read back at the next load; the first load of a pack computes as before.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.preprocessor.JcppProcessor", remap = false)
public abstract class IrisGlslMemoMixin {
    @Inject(method = "glslPreprocessSource", at = @At("HEAD"), cancellable = true)
    private static void sleep$read(String source, Iterable<?> defines, CallbackInfoReturnable<String> cir) {
        String stored = IrisCaches.glslBegin(source, defines);
        if (stored != null) cir.setReturnValue(stored);
    }

    @Inject(method = "glslPreprocessSource", at = @At("RETURN"))
    private static void sleep$write(String source, Iterable<?> defines, CallbackInfoReturnable<String> cir) {
        IrisCaches.glslDone(cir.getReturnValue());
    }
}
