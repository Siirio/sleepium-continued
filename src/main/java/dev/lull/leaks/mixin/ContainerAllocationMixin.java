package dev.lull.leaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chest's isEmpty makes a stream on every ask (hoppers ask each tick); a loop answers the same. */
@Mixin(RandomizableContainerBlockEntity.class)
public abstract class ContainerAllocationMixin {
    @ModifyExpressionValue(require = 0, method = "isEmpty", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/RandomizableContainerBlockEntity;getItems()Lnet/minecraft/core/NonNullList;"))
    private NonNullList<ItemStack> sleep$loop(NonNullList<ItemStack> items, @Cancellable CallbackInfoReturnable<Boolean> cir) {
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                cir.setReturnValue(false);
                return items;
            }
        }
        cir.setReturnValue(true);
        return items;
    }
}
