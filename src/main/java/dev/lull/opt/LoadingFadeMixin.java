package dev.lull.opt;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The loading screen goes away as soon as loading is done, without fading in or out, and the title screen appears at
 * once. Not the same look as vanilla.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingFadeMixin {
    @Shadow private long fadeOutStart;

    /** the third read of fadeIn is the one that holds the screen until its fade-in has finished */
    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/LoadingOverlay;fadeIn:Z", ordinal = 2))
    private boolean sleep$noWait(boolean fadeIn) {
        return false;
    }

    /** loading has ended: the next frame is two seconds into the fade-out, which is where vanilla removes the screen */
    @Inject(method = "render", at = @At("TAIL"))
    private void sleep$skipFade(CallbackInfo ci) {
        if (fadeOutStart > -1L) fadeOutStart = Math.min(fadeOutStart, Util.getMillis() - 2000L);
    }
}
