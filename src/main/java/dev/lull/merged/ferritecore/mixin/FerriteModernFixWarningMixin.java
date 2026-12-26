package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ModernFix looks for FerriteCore by its mod id and warns "memory usage will be very high" without it. Its only such
 * warning is that one, and these savings are built in here, so the check is answered "off". Applies only while the
 * built-in mechanisms do (FerritePlugin), so beside FerriteCore nothing changes.
 */
@Pseudo
@Mixin(targets = "org.embeddedt.modernfix.forge.init.ModernFixForge", remap = false)
public abstract class FerriteModernFixWarningMixin {
    @ModifyExpressionValue(method = "commonSetup", require = 0, at = @At(value = "INVOKE",
            target = "Lorg/embeddedt/modernfix/core/ModernFixMixinPlugin;isOptionEnabled(Ljava/lang/String;)Z"))
    private boolean sleep$noFerriteWarning(boolean enabled) {
        return false;
    }
}
