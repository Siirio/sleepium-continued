package dev.lull.opt;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lull.merged.fullbright.Fullbright;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Full brightness: the whole world is lit, and the game skips most of its own light work. G turns it on and off.
 * Looks very different from vanilla.
 */
@Mixin(LightTexture.class)
public abstract class FullbrightLightmapMixin {
    @Shadow @Final private DynamicTexture lightTexture;
    @Shadow @Final private NativeImage lightPixels;
    @Shadow private boolean updateLightTexture;

    /** the light map holds white: so it does when the game creates it */
    @Unique private boolean sleep$white = true;

    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void sleep$white(float partialTick, CallbackInfo ci) {
        if (!Fullbright.on) {
            if (sleep$white) {
                sleep$white = false;
                updateLightTexture = true;   // compute it now, not at the next tick
            }
            return;
        }
        ci.cancel();
        if (sleep$white) return;
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) lightPixels.setPixelRGBA(x, y, -1);
        }
        lightTexture.upload();
        sleep$white = true;
    }
}
