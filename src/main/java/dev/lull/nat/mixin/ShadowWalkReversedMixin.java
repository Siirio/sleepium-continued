package dev.lull.nat.mixin;

import dev.lull.nat.ShadowFrustum;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.CullShape;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.Frustum;
import net.irisshaders.iris.shadows.frustum.BoxCuller;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.advanced.ReversedAdvancedShadowCullingFrustum", remap = false)
public abstract class ShadowWalkReversedMixin implements Frustum {
    @Shadow(remap = false) @Final private BoxCuller distanceCuller;

    @Override
    public boolean shape(CullShape out) {
        ShadowFrustum base = (ShadowFrustum) (Object) this;
        if (!base.sleep$planes(out)) return false;
        BoxCuller near = ((ShadowWalkBoxedAccessor) (Object) this).sleep$boxCuller();
        if (distanceCuller != null) {
            out.rejects = true;
            out.rejectDistance = ((ShadowWalkBoxCullerAccessor) (Object) distanceCuller).sleep$maxDistance();
        }
        if (near != null) {
            out.accepts = true;
            out.acceptDistance = ((ShadowWalkBoxCullerAccessor) (Object) near).sleep$maxDistance();
        }
        return true;
    }
}
