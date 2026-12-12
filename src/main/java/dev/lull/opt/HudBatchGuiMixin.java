package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.hudbatch.HudBatching;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The element is drawn as one batch (HudBatching). */
@Mixin(value = Gui.class)
public abstract class HudBatchGuiMixin {
    @WrapMethod(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/scores/Objective;)V")
    private void sleep$displayScoreboardSidebar0(GuiGraphics a0, Objective a1, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderCrosshair(Lnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderCrosshair1(GuiGraphics a0, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderEffects(Lnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderEffects2(GuiGraphics a0, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderHotbar(FLnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderHotbar3(float a0, GuiGraphics a1, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderJumpMeter(Lnet/minecraft/world/entity/PlayerRideableJumping;Lnet/minecraft/client/gui/GuiGraphics;I)V")
    private void sleep$renderJumpMeter4(PlayerRideableJumping a0, GuiGraphics a1, int a2, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1, a2);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderExperienceBar(Lnet/minecraft/client/gui/GuiGraphics;I)V")
    private void sleep$renderExperienceBar5(GuiGraphics a0, int a1, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V", remap = false)   // (Forge's own method)
    private void sleep$renderSelectedItemName6(GuiGraphics a0, int a1, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0, a1);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderPlayerHealth(Lnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderPlayerHealth7(GuiGraphics a0, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0);
        } finally {
            HudBatching.end();
        }
    }

    @WrapMethod(method = "renderVehicleHealth(Lnet/minecraft/client/gui/GuiGraphics;)V")
    private void sleep$renderVehicleHealth8(GuiGraphics a0, Operation<Void> original) {
        HudBatching.begin();
        try {
            original.call(a0);
        } finally {
            HudBatching.end();
        }
    }

    /** the hotbar's slots are drawn before its items */
    @Inject(method = "renderHotbar", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void sleep$slotsFirst(CallbackInfo ci) {
        HudBatching.flush();
    }
}
