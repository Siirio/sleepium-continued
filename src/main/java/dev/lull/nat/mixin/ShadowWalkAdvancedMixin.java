package dev.lull.nat.mixin;

import dev.lull.nat.ShadowFrustum;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.CullShape;
import me.jellysquid.mods.sodium.client.render.viewport.frustum.Frustum;
import net.irisshaders.iris.shadows.frustum.BoxCuller;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.advanced.AdvancedShadowCullingFrustum", remap = false)
public abstract class ShadowWalkAdvancedMixin implements Frustum, ShadowFrustum {
    @Shadow(remap = false) @Final protected BoxCuller boxCuller;
    @Shadow(remap = false) @Final private Vector4f[] planes;
    @Shadow(remap = false) private int planeCount;

    @Override
    public boolean sleep$planes(CullShape out) {
        if (planeCount > CullShape.MAX_PLANES || Boolean.getBoolean("joml.useMathFma")) return false;
        for (int i = 0; i < planeCount; i++) {
            out.planes[i * 4] = planes[i].x;
            out.planes[i * 4 + 1] = planes[i].y;
            out.planes[i * 4 + 2] = planes[i].z;
            out.planes[i * 4 + 3] = planes[i].w;
        }
        out.planeCount = planeCount;
        return true;
    }

    @Override
    public boolean shape(CullShape out) {
        if (!sleep$planes(out)) return false;
        if (boxCuller != null) {
            out.rejects = true;
            out.rejectDistance = ((ShadowWalkBoxCullerAccessor) (Object) boxCuller).sleep$maxDistance();
        }
        return true;
    }
}
