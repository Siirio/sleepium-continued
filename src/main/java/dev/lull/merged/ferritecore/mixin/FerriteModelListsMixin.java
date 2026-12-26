package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.ModelSides;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The quad lists of every SimpleBakedModel, however it was made (see {@link ModelSides}). A subclass may still add to
 * its lists after this constructor, so its lists are only cut to size.
 */
@Mixin(SimpleBakedModel.class)
public abstract class FerriteModelListsMixin {
    @Shadow @Final @Mutable protected List<BakedQuad> unculledFaces;
    @Shadow @Final @Mutable protected Map<Direction, List<BakedQuad>> culledFaces;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sleep$compact(CallbackInfo ci) {
        if (((Object) this).getClass() == SimpleBakedModel.class) {
            unculledFaces = ModelSides.unculled(unculledFaces);
            culledFaces = ModelSides.culled(culledFaces);
        } else {
            sleep$trim(unculledFaces);
            if (culledFaces != null) culledFaces.values().forEach(FerriteModelListsMixin::sleep$trim);
        }
    }

    @Unique
    private static void sleep$trim(List<BakedQuad> quads) {
        if (quads instanceof ArrayList<BakedQuad> list) list.trimToSize();
    }
}
