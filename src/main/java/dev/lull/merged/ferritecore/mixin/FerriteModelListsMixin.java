package dev.lull.merged.ferritecore.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A finished model keeps its builder's quad lists, grown to ten slots for one quad: cut to size. FerriteCore swaps them
 * for immutable lists; trimming keeps them the lists mods may still add to.
 */
@Mixin(SimpleBakedModel.Builder.class)
public abstract class FerriteModelListsMixin {
    @Shadow @Final private List<BakedQuad> unculledFaces;
    @Shadow @Final private Map<Direction, List<BakedQuad>> culledFaces;

    // Forge's own overload (every build goes through it): not renamed, so not remapped
    @Inject(method = "build(Lnet/minecraftforge/client/RenderTypeGroup;Lnet/minecraftforge/client/RenderTypeGroup;)Lnet/minecraft/client/resources/model/BakedModel;",
            at = @At("HEAD"), remap = false)
    private void sleep$trim(CallbackInfoReturnable<BakedModel> cir) {
        sleep$trim(unculledFaces);
        culledFaces.values().forEach(FerriteModelListsMixin::sleep$trim);
    }

    @Unique
    private static void sleep$trim(List<BakedQuad> quads) {
        if (quads instanceof ArrayList<BakedQuad> list) list.trimToSize();
    }
}
