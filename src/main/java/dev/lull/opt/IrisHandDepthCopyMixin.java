package dev.lull.opt;

import dev.lull.optsupport.HandDepthUse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Emberlens copies the whole depth buffer before the hand every frame, for depthtex2, also with a pack none of whose
 * programs reads it. Which programs take the sampler is known once the pipeline is built (IrisHandDepthSamplerMixin):
 * asked and never taken, the copy is left out. Never asked (the hook did not apply), the copy stays.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTargets", remap = false)
public abstract class IrisHandDepthCopyMixin implements HandDepthUse {
    @Unique
    private boolean sleep$asked, sleep$read;

    @Override
    public void sleep$sampled(boolean read) {
        sleep$asked = true;
        sleep$read |= read;
    }

    @Inject(method = "copyPreHandDepth", at = @At("HEAD"), cancellable = true, require = 0)
    private void sleep$unread(CallbackInfo ci) {
        if (sleep$asked && !sleep$read) ci.cancel();
    }
}
