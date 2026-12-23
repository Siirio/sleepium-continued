package dev.lull.leaks.mixin;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zeta keeps its two maps of every recipe after the crawl; the event gets copies and the maps are emptied. */
@Pseudo
@Mixin(targets = "org.violetmoon.zeta.util.handler.RecipeCrawlHandler", remap = false)
public abstract class RecipeCrawlMapsMixin {
    private static final String DIGEST = "Lorg/violetmoon/zeta/event/play/ZRecipeCrawl$Digest;<init>"
            + "(Lcom/google/common/collect/Multimap;Lcom/google/common/collect/Multimap;)V";

    @Shadow @Final private static Multimap<Item, ItemStack> backwardsVanillaDigestion;
    @Shadow @Final private static Multimap<Item, ItemStack> vanillaRecipeDigestion;

    @ModifyArg(require = 0, method = "onTick", index = 0, at = @At(value = "INVOKE", target = DIGEST))
    private static Multimap<Item, ItemStack> sleep$copyFirst(Multimap<Item, ItemStack> digestion) {
        return ArrayListMultimap.create(digestion);
    }

    @ModifyArg(require = 0, method = "onTick", index = 1, at = @At(value = "INVOKE", target = DIGEST))
    private static Multimap<Item, ItemStack> sleep$copySecond(Multimap<Item, ItemStack> digestion) {
        return ArrayListMultimap.create(digestion);
    }

    @Inject(require = 0, method = "onTick", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lorg/violetmoon/zeta/util/handler/RecipeCrawlHandler;fire(Lorg/violetmoon/zeta/event/bus/IZetaPlayEvent;)V"))
    private static void sleep$empty(CallbackInfo ci) {
        backwardsVanillaDigestion.clear();
        vanillaRecipeDigestion.clear();
    }
}
