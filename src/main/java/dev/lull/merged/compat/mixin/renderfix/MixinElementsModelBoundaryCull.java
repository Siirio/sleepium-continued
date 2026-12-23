package dev.lull.merged.compat.mixin.renderfix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.RenderFixFaces;
import dev.lull.merged.compat.core.RenderFixStats;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.ElementsModel;
import net.minecraftforge.client.model.IModelBuilder;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Faces that lie exactly on the block boundary plane they point out of get that side as their cullface, so the game
 * skips them next to a solid neighbour (the picture is the same: such a face can only be seen from the neighbour's
 * cell). ElementsModel.addQuads sends every face without a cullface through addUnculledFace; that one call is where a
 * qualifying face is handed to addCulledFace instead. Client.
 */
@Mixin(value = ElementsModel.class, remap = false)
public abstract class MixinElementsModelBoundaryCull {
    private static final String ADD_QUADS = "addQuads";

    @Inject(method = ADD_QUADS, at = @At("HEAD"), require = 0)
    private void sleepc$begin(IGeometryBakingContext context, IModelBuilder<?> builder, ModelBaker baker,
                              Function<Material, TextureAtlasSprite> sprites, ModelState state, ResourceLocation location, CallbackInfo ci) {
        RenderFixStats.begin(location);
    }

    @Inject(method = ADD_QUADS, at = @At("RETURN"), require = 0)
    private void sleepc$end(IGeometryBakingContext context, IModelBuilder<?> builder, ModelBaker baker,
                            Function<Material, TextureAtlasSprite> sprites, ModelState state, ResourceLocation location, CallbackInfo ci) {
        RenderFixStats.end();
    }

    @WrapOperation(
        method = ADD_QUADS,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/client/model/IModelBuilder;addUnculledFace(Lnet/minecraft/client/renderer/block/model/BakedQuad;)Lnet/minecraftforge/client/model/IModelBuilder;",
            remap = false
        ),
        require = 0
    )
    private IModelBuilder<?> sleepc$cullBoundaryFace(IModelBuilder<?> builder, BakedQuad quad, Operation<IModelBuilder<?>> original,
                                                     @Local(argsOnly = true) IGeometryBakingContext context,
                                                     @Local(argsOnly = true) ResourceLocation location) {
        if (CompatConfig.renderfixCullBoundaryFaces) {
            Direction side = RenderFixFaces.decide(quad, context, location);
            if (side != null) return builder.addCulledFace(side, quad);
        }
        return original.call(builder, quad);
    }
}
