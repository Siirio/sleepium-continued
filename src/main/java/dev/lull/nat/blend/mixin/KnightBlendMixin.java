package dev.lull.nat.blend.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import dev.lull.nat.Blend;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** KnightLib 2.1 uploadInterpolatedFrame: the same blend as GeckoLib's, the loop runs in Rust, the upload stays. */
@Pseudo
@Mixin(targets = "dev.xylonity.knightlib.client.texture.KnightLibAnimatedTextures$Animation", remap = false)
public abstract class KnightBlendMixin {
    @Shadow @Final private NativeImage sheet;

    // the first read of frameHeight is the row loop's test: 0 skips the loop once Rust has written the frame
    @ModifyExpressionValue(method = "uploadInterpolatedFrame", require = 1, at = @At(value = "FIELD", ordinal = 0,
            opcode = Opcodes.GETFIELD,
            target = "Ldev/xylonity/knightlib/client/texture/KnightLibAnimatedTextures$Animation;frameHeight:I"))
    private int sleep$rustLoop(int height, @Local(argsOnly = true) NativeImage out, @Local double mix,
            @Local(index = 6) int ax, @Local(index = 7) int ay, @Local(index = 8) int bx, @Local(index = 9) int by) {
        return Blend.frame(out, sheet, ax, ay, bx, by, mix) ? 0 : height;
    }
}
