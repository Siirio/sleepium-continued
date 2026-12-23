package dev.lull.nat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.frustum.BoxCuller", remap = false)
public interface ShadowWalkBoxCullerAccessor {
    @Accessor(value = "maxDistance", remap = false)
    double sleep$maxDistance();
}
