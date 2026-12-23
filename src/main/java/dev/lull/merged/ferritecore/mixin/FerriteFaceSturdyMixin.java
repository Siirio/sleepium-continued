package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.Shared;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the state cache's private "which faces support" array, only read after the constructor: one per content */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache")
public abstract class FerriteFaceSturdyMixin {
    @Shadow @Final @Mutable private boolean[] faceSturdy;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sleep$share(CallbackInfo ci) {
        faceSturdy = Shared.flags(faceSturdy);
    }
}
