package dev.lull.opt;

import dev.lull.optsupport.ShadowTerrainCache;
import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionFlags;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/**
 * Part of IrisShadowTerrainCacheMixin: every mesh Embium writes or removes on an upload is told to the kept shadow
 * image with the section's place, so a section outside the image's box leaves it alone. A translucent re-sort goes
 * another way (uploadResorts) and changes no pixel of the layers the image holds. Unloaded sections are told by
 * {@link IrisMeshRemovalMixin}.
 */
@Pseudo
@Mixin(value = RenderRegionManager.class, remap = false)
public abstract class IrisMeshVersionMixin {
    @Inject(method = "uploadMeshes(Lme/jellysquid/mods/sodium/client/gl/device/CommandList;Lme/jellysquid/mods/sodium/client/render/chunk/region/RenderRegion;Ljava/util/Collection;)V",
            at = @At("HEAD"))
    private void sleep$uploaded(CommandList commandList, RenderRegion region, Collection<ChunkBuildOutput> results, CallbackInfo ci) {
        for (ChunkBuildOutput result : results) {
            // Before upload the section still describes the old mesh. Never ignore a removal or portal change.
            if (result.info != null && result.meshes.isEmpty()
                    && (result.render.getFlags() & (1 << RenderSectionFlags.HAS_BLOCK_GEOMETRY)) == 0
                    && result.info.visibilityData == result.render.getVisibilityData()) continue;
            ShadowTerrainCache.meshChanged(result.render.getOriginX(), result.render.getOriginY(), result.render.getOriginZ());
        }
    }
}
