package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.spectator.SpectatorGui;
import net.minecraft.client.gui.spectator.categories.SpectatorPage;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SpectatorGui.class)
public abstract class HudBatchSpectatorMixin {
    @WrapMethod(method = "renderPage")
    private void sleep$page(GuiGraphics graphics, float alpha, int x, int y, SpectatorPage page, Operation<Void> draw) {
        HudBatching.begin();
        try {
            draw.call(graphics, alpha, x, y, page);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderTooltip")
    private void sleep$tooltip(GuiGraphics graphics, Operation<Void> draw) {
        HudBatching.begin();
        try {
            draw.call(graphics);
        } finally {
            HudBatching.end();
        }
    }
}
