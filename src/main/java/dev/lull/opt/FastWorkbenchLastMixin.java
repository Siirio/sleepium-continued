package dev.lull.opt;

import dev.lull.merged.fastworkbench.LastRecipe;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FastWorkbenchResultMixin's memory: vanilla forgets the recipe as soon as its result is taken. */
@Mixin(ResultContainer.class)
public abstract class FastWorkbenchLastMixin implements LastRecipe {
    @Unique private Recipe<?> sleep$last;

    @Override
    public Recipe<?> sleep$last() {
        return sleep$last;
    }

    @Inject(method = "setRecipeUsed", at = @At("HEAD"))
    private void sleep$keep(Recipe<?> recipe, CallbackInfo ci) {
        if (recipe != null) sleep$last = recipe;
    }
}
