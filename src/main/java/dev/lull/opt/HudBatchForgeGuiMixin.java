package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;

/** The element is drawn as one batch (HudBatching). */
@Mixin(value = ForgeGui.class, remap = false)
public abstract class HudBatchForgeGuiMixin {
    @WrapMethod(method = "renderArmor(Lnet/minecraft/client/gui/GuiGraphics;II)V")
    private void sleep$renderArmor0(GuiGraphics a0, int a1, int a2, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderAir(IILnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderAir1(int a0, int a1, GuiGraphics a2, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderFood(IILnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderFood2(int a0, int a1, GuiGraphics a2, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderTitle(IIFLnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderTitle3(int a0, int a1, float a2, GuiGraphics a3, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2, a3);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderHealthMount(IILnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderHealthMount4(int a0, int a1, GuiGraphics a2, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2);
        } finally {
            HudBatching.end();
        }
    }
}
