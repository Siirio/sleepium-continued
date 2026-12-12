package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;

/** The element is drawn as one batch (HudBatching). */
@Mixin(value = ChatComponent.class)
public abstract class HudBatchChatMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/gui/GuiGraphics;III)V")
    private void sleep$render0(GuiGraphics a0, int a1, int a2, int a3, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2, a3);
        } finally {
            HudBatching.end();
        }
    }
}
