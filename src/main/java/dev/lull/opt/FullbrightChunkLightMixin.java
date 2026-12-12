package dev.lull.opt;

import dev.lull.merged.fullbright.Fullbright;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FullbrightLightmapMixin's part of meshes and entities: full light without looking it up. */
@Mixin(LevelRenderer.class)
public abstract class FullbrightChunkLightMixin {
    @Inject(method = {"getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I",
            "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I"},
            at = @At("HEAD"), cancellable = true)
    private static void sleep$full(CallbackInfoReturnable<Integer> cir) {
        if (Fullbright.on) cir.setReturnValue(LightTexture.FULL_BRIGHT);
    }
}
