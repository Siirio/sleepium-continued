package dev.lull.opt;

import dev.lull.merged.fastworkbench.PlacingMenu;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FastWorkbenchPlaceMixin's two grids: no result while the recipe book is still filling them. */
@Mixin({CraftingMenu.class, InventoryMenu.class})
public abstract class FastWorkbenchGridMixin {
    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void sleep$later(Container container, CallbackInfo ci) {
        if (((PlacingMenu) (Object) this).sleep$placing()) ci.cancel();
    }
}
