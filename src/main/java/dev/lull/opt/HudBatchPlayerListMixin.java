package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;

/** The element is drawn as one batch (HudBatching). */
@Mixin(value = PlayerTabOverlay.class)
public abstract class HudBatchPlayerListMixin {
    @WrapMethod(method = "render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/world/scores/Scoreboard;Lnet/minecraft/world/scores/Objective;)V")
    private void sleep$render0(GuiGraphics a0, int a1, Scoreboard a2, Objective a3, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2, a3);
        } finally {
            HudBatching.end();
        }
    }
}
