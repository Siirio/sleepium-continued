package dev.lull.opt;

import net.minecraft.Util;
import net.minecraftforge.client.loading.ForgeLoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** LoadingFadeMixin for Forge's own loading screen at game start, which has its own fade-out. */
@Mixin(ForgeLoadingOverlay.class)
public abstract class LoadingFadeForgeMixin {
    @Shadow(remap = false) private long fadeOutStart;

    @Inject(method = "render", at = @At("TAIL"))
    private void sleep$skipFade(CallbackInfo ci) {
        if (fadeOutStart > -1L) fadeOutStart = Math.min(fadeOutStart, Util.getMillis() - 2000L);
    }
}
