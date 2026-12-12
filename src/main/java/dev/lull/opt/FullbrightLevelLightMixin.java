package dev.lull.opt;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lull.merged.fullbright.Fullbright;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FullbrightLightmapMixin: light levels read on the render thread are 15. The server's are untouched. */
@Mixin(value = LevelLightEngine.class, priority = 1500)
public abstract class FullbrightLevelLightMixin {
    @Inject(method = "getRawBrightness", at = @At("HEAD"), cancellable = true)
    private void sleep$full(BlockPos pos, int amount, CallbackInfoReturnable<Integer> cir) {
        if (Fullbright.on && RenderSystem.isOnRenderThread()) cir.setReturnValue(15);
    }
}
