package dev.lull.merged.compat.mixin.renderfix;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.RenderFixAlpha;
import dev.lull.merged.compat.core.RenderFixStats;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.BlockGeometryBakingContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A model whose render_type is translucent but whose face textures only have alpha 0 or 255 is drawn cutout_mipped
 * instead: no blending, no translucent sorting, and the translucent pass does not have to be walked for it. Mipmaps
 * stay on because the translucent pass samples with them; the difference is that the blurred edges of the small
 * mip levels are cut at alpha 0.1 instead of blended. The hint is asked on the model being baked and, when that model
 * has none of its own, on its parent, so the parent's answer is told apart (it is the CUTOUT instance) and decided
 * again for the child's own textures. Client.
 */
@Mixin(value = BlockGeometryBakingContext.class, remap = false)
public abstract class MixinGeometryContextBinaryAlpha {
    @Unique private static final ResourceLocation SLEEPC$TRANSLUCENT = new ResourceLocation("translucent");
    @Unique private static final ResourceLocation SLEEPC$CUTOUT = new ResourceLocation("cutout_mipped");

    @Shadow @Final public BlockModel owner;
    /** 0 not decided, 1 draw cutout, 2 leave translucent */
    @Unique private byte sleepc$verdict;

    @Inject(method = "getRenderTypeHint", at = @At("RETURN"), cancellable = true, require = 0)
    private void sleepc$cutoutForBinaryAlpha(CallbackInfoReturnable<ResourceLocation> cir) {
        if (!CompatConfig.renderfixCutoutBinaryAlpha) return;
        ResourceLocation hint = cir.getReturnValue();
        boolean parentSwapped = hint == SLEEPC$CUTOUT;
        if (!parentSwapped && (hint == null || !hint.getNamespace().equals("minecraft") || !hint.getPath().equals("translucent"))) return;
        byte verdict = this.sleepc$verdict;
        if (verdict == 0) {
            String blocked;
            try {
                blocked = RenderFixAlpha.blockedBy(this.owner);
            } catch (RuntimeException unreadable) {
                blocked = "model not readable";
            }
            RenderFixStats.cutoutVerdict(this.owner.name, blocked == null ? "converted" : blocked);
            verdict = this.sleepc$verdict = (byte) (blocked == null ? 1 : 2);
        }
        if (verdict == 1) {
            cir.setReturnValue(SLEEPC$CUTOUT);
        } else if (parentSwapped) {
            cir.setReturnValue(SLEEPC$TRANSLUCENT);
        }
    }
}
