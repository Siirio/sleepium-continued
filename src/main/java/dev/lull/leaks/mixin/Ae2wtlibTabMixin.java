package dev.lull.leaks.mixin;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AE2 Wireless Terminals adds its creative tab's stacks to one list again and again; it is refilled instead. */
@Pseudo
@Mixin(targets = "de.mari_023.ae2wtlib.AE2WTLibCreativeTab", remap = false)
public abstract class Ae2wtlibTabMixin {
    @Shadow @Final private static List<ItemStack> items;

    @Inject(require = 0, method = "buildDisplayItems", at = @At("HEAD"))
    private static void sleep$refill(CallbackInfo ci) throws ReflectiveOperationException {
        items.clear();
        Method add = Class.forName("de.mari_023.ae2wtlib.AE2wtlib").getDeclaredMethod("addToCreativeTab");
        add.setAccessible(true);
        add.invoke(null);
    }
}
