package dev.lull.opt;

import dev.lull.optsupport.adaptive.VisibilityCache;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Process only the pending checks that fit the render budget. */
@Mixin(GameRenderer.class)
public abstract class OcclusionFrameMixin {
    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void sleep$ask(CallbackInfo ci) {
        VisibilityCache.endFrame();
    }
}
