package dev.lull.nat.mixin;

import me.jellysquid.mods.sodium.client.render.viewport.frustum.CullShape;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.Frustum;
import net.irisshaders.iris.shadows.frustum.BoxCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.fallback.BoxCullingFrustum", remap = false)
public abstract class ShadowWalkBoxMixin implements Frustum {
    @Shadow(remap = false) private BoxCuller boxCuller;

    @Override
    public boolean shape(CullShape out) {
        out.rejects = true;
        out.rejectDistance = ((ShadowWalkBoxCullerAccessor) (Object) boxCuller).sleep$maxDistance();
        return true;
    }
}
