package dev.lull.opt;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** LoadingFadeMixin's title screen: the first one after loading is made without its fade-in. */
@Mixin(Minecraft.class)
public abstract class LoadingFadeTitleMixin {
    @ModifyArg(method = "setInitialScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/TitleScreen;<init>(Z)V"))
    private boolean sleep$noFade(boolean fading) {
        return false;
    }
}
