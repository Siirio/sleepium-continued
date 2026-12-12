package dev.lull.opt;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.lull.merged.fullbright.Fullbright;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FullbrightLightmapMixin: the client does not spread block light on the render thread; the server's is unchanged. */
@Mixin(value = BlockLightEngine.class, priority = 1500)
public abstract class FullbrightBlockLightMixin {
    @Inject(method = {"propagateIncrease", "propagateDecrease"}, at = @At("HEAD"), cancellable = true)
    private void sleep$skip(CallbackInfo ci) {
        if (Fullbright.on && RenderSystem.isOnRenderThread()) ci.cancel();
    }
}
