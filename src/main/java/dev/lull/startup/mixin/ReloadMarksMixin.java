package dev.lull.startup.mixin;

import dev.lull.startup.ReloadTimer;
import java.util.List;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.SimpleReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Every resource reload (client resources at start and on F3+T, server data at each world load) hands its listeners to
 * the clock of {@link ReloadTimer}: the next launch's log lists the listeners that took the time. Log only.
 */
@Mixin(SimpleReloadInstance.class)
public abstract class ReloadMarksMixin {
    @ModifyVariable(method = "create", at = @At("HEAD"), argsOnly = true)
    private static List<PreparableReloadListener> sleep$timed(List<PreparableReloadListener> listeners) {
        return ReloadTimer.wrap(Thread.currentThread().getName(), listeners);
    }
}
