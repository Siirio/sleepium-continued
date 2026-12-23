package dev.lull.leaks.mixin;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aether keeps the thrower of a dropped item as an object, which keeps its world; the id finds the same entity. */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.capability.item.DroppedItemCapability", remap = false)
public abstract class DroppedItemOwnerMixin {
    @Shadow @Final private ItemEntity itemEntity;
    @Unique private UUID sleep$owner;

    @Inject(require = 0, method = "setOwner", at = @At("HEAD"), cancellable = true)
    private void sleep$keepId(Entity owner, CallbackInfo ci) {
        if (owner != null) sleep$owner = owner.getUUID();
        ci.cancel();
    }

    @Inject(require = 0, method = "getOwner", at = @At("HEAD"), cancellable = true)
    private void sleep$findById(CallbackInfoReturnable<Entity> cir) {
        cir.setReturnValue(sleep$owner != null && itemEntity.level() instanceof ServerLevel level ? level.getEntity(sleep$owner) : null);
    }
}
