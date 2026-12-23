package dev.lull.leaks.mixin;

import dev.lull.leaks.Tracked;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the objects {@link Tracked} moves to a new level or player: their mods keep no list of them. */
@Pseudo
@Mixin(targets = {
        "com.github.alexthe666.citadel.client.model.ModelAnimator",
        "org.cyclops.cyclopscore.client.model.DelegatingDynamicItemAndBlockModel",
        "fzzyhmstrs.emi_loot.util.stack.EntityEmiStack",
        "me.cominixo.betterf3.modules.LocationModule",
        "jeresources.util.MobTableBuilder",
        "jeresources.entry.MobEntry",
        "jeresources.entry.AbstractVillagerEntry",
        "me.desht.pneumaticcraft.common.block.entity.ProgrammableControllerBlockEntity",
        "me.desht.pneumaticcraft.common.block.entity.AerialInterfaceBlockEntity",
        "mezz.jei.gui.recipes.RecipeTransferButton",
        "mezz.jei.gui.recipes.layouts.LazySortedRecipeLayoutList",
        "com.lowdragmc.lowdraglib.gui.modular.ModularUI",
        "de.maxhenkel.easyvillagers.blocks.tileentity.render.ConverterRenderer",
        "de.maxhenkel.easyvillagers.blocks.tileentity.render.IronFarmRenderer",
}, remap = false)
public abstract class TrackedInstanceMixin {
    @Inject(method = "<init>*", at = @At("RETURN"), require = 0)
    private void sleep$remember(CallbackInfo ci) {
        Tracked.remember(this);
    }
}
