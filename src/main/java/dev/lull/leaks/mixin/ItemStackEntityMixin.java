package dev.lull.leaks.mixin;

import dev.lull.leaks.LeakSwitches;
import dev.lull.leaks.VanillaReleases;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An empty stack (ItemStack.EMPTY is one object for the whole game) takes no entity: it would keep that entity's level.
 * Client stacks that take one are remembered, to let go when the level is left.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackEntityMixin {
    @Inject(method = "setEntityRepresentation", at = @At("HEAD"), cancellable = true)
    private void sleep$noEntityOnEmpty(Entity entity, CallbackInfo ci) {
        if (entity == null) return;
        if (((ItemStack) (Object) this).isEmpty() && LeakSwitches.on("emptystack")) ci.cancel();
        else if (entity.level().isClientSide() && LeakSwitches.on("framestacks"))
            VanillaReleases.shownBy((ItemStack) (Object) this);
    }
}
