package dev.lull.opt;

import dev.lull.optsupport.ShadowTerrainCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Part of IrisShadowTerrainCacheMixin: the kept terrain image goes when the shadow targets do. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderTargets", remap = false)
public abstract class IrisShadowTargetsFreeMixin {
    @Inject(method = "destroy", at = @At("HEAD"))
    private void sleep$free(CallbackInfo ci) {
        ShadowTerrainCache.release();
    }
}
