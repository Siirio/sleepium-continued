package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.ShapeDedup;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A state's cached shapes, swapped for the kept equal ones inside the cache's constructor: before anything reads the
 * cache, and without touching BlockStateBase, whose reads of it ModernFix redirects.
 */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
public abstract class FerriteShapeMixin {
    @Shadow @Final @Mutable protected VoxelShape collisionShape;
    @Shadow @Final @Mutable VoxelShape[] occlusionShapes;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sleep$share(CallbackInfo ci) {
        collisionShape = ShapeDedup.collision(collisionShape);
        occlusionShapes = ShapeDedup.occlusion(occlusionShapes);
    }
}
