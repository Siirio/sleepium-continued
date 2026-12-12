package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emberlens (Iris) builds its shader pipeline at the title screen for the overworld, and builds it again at every world
 * join: its dimension-change check compares dimension ids by object, but each id asked for is a new object, so the
 * same dimension always looks changed. Here the id handed out is the last one when it names the same dimension, so the
 * check sees "same dimension" and keeps the pipeline it has (built for that dimension; the build reads nothing from the
 * world). A real dimension change still rebuilds; shaders switched on or off rebuild as before.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public abstract class IrisDimensionShareMixin {
    @Inject(method = "getCurrentDimension", at = @At("RETURN"), cancellable = true)
    private static void sleep$shared(CallbackInfoReturnable<Object> cir) {
        Object shared = dev.lull.optsupport.IrisDimensionShare.shared(cir.getReturnValue());
        if (shared != null) cir.setReturnValue(shared);
    }
}
