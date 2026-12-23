package dev.lull.leaks.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTickList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The spare map that takes changes during a walk keeps the old map's entities, removed ones too, until the next such
 * change. Vanilla empties it before every use, so emptying it after the walk changes nothing.
 */
@Mixin(EntityTickList.class)
public abstract class EntityTickListMixin {
    @Shadow
    private Int2ObjectMap<Entity> passive;
    @Shadow
    private Int2ObjectMap<Entity> iterated;

    @Inject(method = "forEach", at = @At("RETURN"))
    private void sleep$emptySpare(Consumer<Entity> consumer, CallbackInfo ci) {
        if (iterated == null) passive.clear();
    }
}
