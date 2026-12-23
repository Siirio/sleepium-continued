package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class HudBatchSlotsMixin {
    @Unique private boolean sleep$batchingSlots;

    // Keep backgrounds, foreground events and carried items outside the slot batch.
    @WrapMethod(method = "render")
    private void sleep$renderSlots(GuiGraphics graphics, int x, int y, float tick, Operation<Void> draw) {
        boolean parent = sleep$batchingSlots;
        sleep$batchingSlots = false;
        try {
            draw.call(graphics, x, y, tick);
        } finally {
            sleep$finishSlots();
            sleep$batchingSlots = parent;
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V"), require = 0)
    private void sleep$startSlots(CallbackInfo ci) {
        if (!sleep$batchingSlots) {
            HudBatching.begin();
            sleep$batchingSlots = true;
        }
    }

    // Draw the selected slot before its highlight, even when other slots follow.
    @Inject(method = "render", at = {
            @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"),
            @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V")
    }, require = 0)
    private void sleep$endSlots(CallbackInfo ci) {
        sleep$finishSlots();
    }

    @Unique
    private void sleep$finishSlots() {
        if (sleep$batchingSlots) {
            sleep$batchingSlots = false;
            HudBatching.end();
        }
    }
}
