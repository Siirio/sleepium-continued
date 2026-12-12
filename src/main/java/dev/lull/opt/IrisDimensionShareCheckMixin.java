package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * IrisDimensionShareMixin's check mode ({@code -Dlab.verify.IrisDimensionShareMixin=true}, the only case it is applied):
 * the rebuild at join runs as before, and the pipeline it builds is compared field by field with the one it replaced
 * (IrisDimensionShare.fingerprint).
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.PipelineManager", remap = false)
public abstract class IrisDimensionShareCheckMixin {
    @Inject(method = "destroyPipeline", at = @At("HEAD"))
    private void sleep$before(CallbackInfo ci) {
        dev.lull.optsupport.IrisDimensionShare.before(this);
    }

    @Inject(method = "preparePipeline", at = @At("RETURN"))
    private void sleep$after(@Coerce Object dimension, CallbackInfoReturnable<Object> cir) {
        dev.lull.optsupport.IrisDimensionShare.after(dimension, cir.getReturnValue());
    }
}
