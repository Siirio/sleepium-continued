package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;

/** The element is drawn as one batch (HudBatching). */
@Mixin(value = BossHealthOverlay.class)
public abstract class HudBatchBossBarMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$render0(GuiGraphics a0, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0);
        } finally {
            HudBatching.end();
        }
    }
}
