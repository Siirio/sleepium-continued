package dev.lull.opt;

import dev.lull.optsupport.MapAtlas;
import net.minecraft.client.gui.MapRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link MapAtlas}: emptied with the renderer's maps. */
@Mixin(MapRenderer.class)
public abstract class IfMapRendererMixin {
    @Inject(method = "resetData", at = @At("RETURN"))
    private void sleep$clearAtlas(CallbackInfo ci) {
        MapAtlas.clear();
    }
}
