package dev.lull.opt;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lull.merged.fullbright.Fullbright;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FullbrightLevelLightMixin's twin for one light engine's own reads. */
@Mixin(value = LightEngine.class, priority = 1500)
public abstract class FullbrightLightEngineMixin {
    @Inject(method = "getLightValue", at = @At("HEAD"), cancellable = true)
    private void sleep$full(BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (Fullbright.on && RenderSystem.isOnRenderThread()) cir.setReturnValue(15);
    }
}
