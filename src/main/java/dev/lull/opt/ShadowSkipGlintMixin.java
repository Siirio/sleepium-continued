package dev.lull.opt;

import dev.lull.optsupport.ShaderPack;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ShadowSkipSignMixin's enchantment glint: no second pass over enchanted items in the shadow map. */
@Mixin(ItemStack.class)
public abstract class ShadowSkipGlintMixin {
    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void sleep$noShadowGlint(CallbackInfoReturnable<Boolean> cir) {
        if (ShaderPack.shadowPass()) cir.setReturnValue(false);
    }
}
