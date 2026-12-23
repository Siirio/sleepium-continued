package dev.lull.startup.mixin;

import dev.lull.startup.StartupMarks;
import dev.lull.startup.StartupSummary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The loading screen is taken away for the first time: the menu is up, and the start's summary is logged. */
@Mixin(Minecraft.class)
public abstract class MenuSummaryMixin {
    @Inject(method = "setOverlay", at = @At("HEAD"))
    private void sleep$menu(Overlay next, CallbackInfo ci) {
        if (next == null && ((Minecraft) (Object) this).getOverlay() instanceof LoadingOverlay && StartupMarks.menuReached())
            StartupSummary.print();
    }
}
