package dev.lull.opt;

import dev.lull.optsupport.FoliagePrepass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emberlens' depth pre-pass draws the cut-out layer instead of the solid one. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class FoliagePrepassDrawMixin {
    @Shadow
    public abstract void renderLayer(me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices matrices,
                                     me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass pass,
                                     double x, double y, double z);

    @Inject(method = "renderLayer", at = @At("HEAD"), cancellable = true)
    private void sleep$foliageDepth(me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices matrices,
                                    me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass pass,
                                    double x, double y, double z, CallbackInfo ci) {
        if (pass == me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.SOLID && FoliagePrepass.drawing()) {
            renderLayer(matrices, me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses.CUTOUT, x, y, z);
            ci.cancel();
        }
    }
}
