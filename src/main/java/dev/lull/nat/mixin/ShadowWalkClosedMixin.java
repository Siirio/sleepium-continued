package dev.lull.nat.mixin;

import me.jellysquid.mods.sodium.client.render.viewport.frustum.CullShape;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.CullEverythingFrustum", remap = false)
public abstract class ShadowWalkClosedMixin implements Frustum {
    @Override
    public boolean shape(CullShape out) {
        out.rejects = true;
        out.rejectDistance = Double.NEGATIVE_INFINITY;
        return true;
    }
}
