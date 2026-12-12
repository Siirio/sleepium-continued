package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.fastworkbench.PlacingMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** FastWorkbenchResultMixin's recipe book: the result is worked out once the grid is filled, not after every item. */
@Mixin(RecipeBookMenu.class)
public abstract class FastWorkbenchPlaceMixin implements PlacingMenu {
    @Unique private boolean sleep$placing;

    @Override
    public boolean sleep$placing() {
        return sleep$placing;
    }

    @WrapMethod(method = "handlePlacement")
    private void sleep$once(boolean placeAll, Recipe<?> recipe, ServerPlayer player, Operation<Void> original) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        // vanilla's two grids only: their slotsChanged is skipped while the flag is set (FastWorkbenchGridMixin)
        if (!(menu instanceof CraftingMenu) && !(menu instanceof InventoryMenu)) {
            original.call(placeAll, recipe, player);
            return;
        }
        sleep$placing = true;
        try {
            original.call(placeAll, recipe, player);
        } finally {
            sleep$placing = false;
            menu.slotsChanged(menu.getSlot(1).container);   // slot 1: the grid's first
        }
    }
}
