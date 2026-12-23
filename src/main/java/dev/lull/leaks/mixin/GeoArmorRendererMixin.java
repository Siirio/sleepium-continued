package dev.lull.leaks.mixin;

import dev.lull.leaks.ClientReleases;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every armor renderer is remembered: they are made and held by items, with no list of them anywhere. */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoArmorRenderer", remap = false)
public abstract class GeoArmorRendererMixin {
    @Inject(method = "<init>*", at = @At("RETURN"), require = 0)
    private void sleep$remember(CallbackInfo ci) {
        ClientReleases.armorRenderer(this);
    }
}
