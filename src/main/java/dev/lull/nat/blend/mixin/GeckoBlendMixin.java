package dev.lull.nat.blend.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import dev.lull.nat.Blend;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * GeckoLib 4.8 generateInterpolatedFrame: the pixel loop runs in Rust, its upload stays. The loop's first test of the
 * frame height gets 0 when Rust has written the frame. Both injectors are required: one without the other is wrong.
 */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.cache.texture.AnimatableTexture$AnimationContents$Texture", remap = false)
public abstract class GeckoBlendMixin {
    @Shadow @Final protected int framePanelSize;

    @Unique private int sleep$frameA;

    // the second read of Frame.index in the method is the current frame's, just before the loop
    @ModifyExpressionValue(method = "generateInterpolatedFrame", require = 1, at = @At(value = "FIELD", ordinal = 1,
            target = "Lsoftware/bernie/geckolib/cache/texture/AnimatableTexture$AnimationContents$Frame;index:I"))
    private int sleep$frameA(int index) {
        sleep$frameA = index;
        return index;
    }

    @ModifyExpressionValue(method = "generateInterpolatedFrame", require = 1, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/platform/NativeImage;getHeight()I", remap = true))
    private int sleep$rustLoop(int height, @Local(argsOnly = true, ordinal = 0) NativeImage sheet,
            @Local(argsOnly = true, ordinal = 1) NativeImage out, @Local double mix, @Local(index = 7) int frameB) {
        int width = out.getWidth();
        boolean done = Blend.frame(out, sheet,
                sleep$frameA % framePanelSize * width, sleep$frameA / framePanelSize * height,
                frameB % framePanelSize * width, frameB / framePanelSize * height, mix);
        return done ? 0 : height;
    }
}
