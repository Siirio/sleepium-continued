package dev.lull.opt;

import dev.lull.optsupport.ShadowTerrainCache;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Part of {@link IrisMeshVersionMixin}: a section leaving its region takes its meshes with it. */
@Pseudo
@Mixin(value = RenderRegion.class, remap = false)
public abstract class IrisMeshRemovalMixin {
    @Inject(method = "removeSection", at = @At("HEAD"))
    private void sleep$removed(RenderSection section, CallbackInfo ci) {
        ShadowTerrainCache.meshChanged(section.getOriginX(), section.getOriginY(), section.getOriginZ());
    }
}
