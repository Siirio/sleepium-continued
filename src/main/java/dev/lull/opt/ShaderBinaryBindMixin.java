package dev.lull.opt;

import com.mojang.blaze3d.platform.GlStateManager;
import dev.lull.optsupport.ShaderBinaryCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Part of ShaderBinaryCacheMixin: the attribute names a program is linked with belong to its cache key. */
@Mixin(GlStateManager.class)
public abstract class ShaderBinaryBindMixin {
    @Inject(method = "_glBindAttribLocation", at = @At("HEAD"), remap = false)
    private static void sleep$bound(int program, int index, CharSequence name, CallbackInfo ci) {
        ShaderBinaryCache.bound(program, index, name);
    }
}
