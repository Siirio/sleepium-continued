package dev.lull.nat.mixin;

import net.irisshaders.iris.shadows.frustum.BoxCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.advanced.AdvancedShadowCullingFrustum", remap = false)
public interface ShadowWalkBoxedAccessor {
    @Accessor(value = "boxCuller", remap = false)
    BoxCuller sleep$boxCuller();
}
