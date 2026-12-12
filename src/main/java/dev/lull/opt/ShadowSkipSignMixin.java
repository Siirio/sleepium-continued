package dev.lull.opt;

import dev.lull.optsupport.ShaderPack;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a shader pack: sign text, banner patterns, enchantment glint and maps in item frames are left out of the shadow
 * map, where they cannot be told apart from what is under them. Without a shader pack nothing changes.
 */
@Mixin(SignRenderer.class)
public abstract class ShadowSkipSignMixin {
    @Inject(method = "renderSignText", at = @At("HEAD"), cancellable = true)
    private void sleep$noShadowText(CallbackInfo ci) {
        if (ShaderPack.shadowPass()) ci.cancel();
    }
}
