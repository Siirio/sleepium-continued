package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CommandSuggestions.class)
public abstract class HudBatchSuggestionsMixin {
    // End the list before ChatScreen draws hovered links or other tooltips.
    @WrapMethod(method = "render")
    private void sleep$suggestions(GuiGraphics graphics, int x, int y, Operation<Void> draw) {
        HudBatching.begin();
        try {
            draw.call(graphics, x, y);
        } finally {
            HudBatching.end();
        }
    }
}
