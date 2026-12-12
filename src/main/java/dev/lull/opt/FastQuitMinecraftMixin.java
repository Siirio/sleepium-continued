package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.fastquit.FrameRunner;
import dev.lull.merged.fastquit.SavingWorlds;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaving a world returns to the menu while its server goes on saving. (After FastQuit by KingContaria, MIT.) */
@Mixin(Minecraft.class)
public abstract class FastQuitMinecraftMixin implements FrameRunner {
    @Shadow
    private void runTick(boolean renderLevel) {}

    @Override
    public void sleep$frame() {
        runTick(false);
    }

    @WrapOperation(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/server/IntegratedServer;isShutdown()Z"))
    private boolean sleep$goOn(IntegratedServer server, Operation<Boolean> original) {
        if (!original.call(server)) SavingWorlds.leave(server);
        return true;
    }

    // the "Saving world" screen would only flash by
    @WrapOperation(method = "updateScreenAndTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;runTick(Z)V"))
    private void sleep$noSaveScreen(Minecraft minecraft, boolean renderLevel, Operation<Void> original, Screen screen) {
        if (screen instanceof GenericDirtMessageScreen && screen.getTitle().equals(Component.translatable("menu.savingLevel"))) return;
        original.call(minecraft, renderLevel);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void sleep$saveBeforeClosing(CallbackInfo ci) {
        SavingWorlds.exit();
    }

    @Inject(method = "crash", at = @At("HEAD"))
    private static void sleep$saveBeforeCrashing(CrashReport report, CallbackInfo ci) {
        SavingWorlds.exit();
    }
}
