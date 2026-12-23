package dev.lull.leaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Moonlight removes fake levels while it walks the map that holds them, so some are never released. */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.moonlight.core.misc.FakeLevelManager", remap = false)
public abstract class FakeLevelListMixin {
    @WrapOperation(require = 0, method = "invalidateAll", at = @At(value = "INVOKE", target = "Ljava/util/Map;values()Ljava/util/Collection;"))
    private static Collection<Object> sleep$walkACopy(Map<?, ?> levels, Operation<Collection<Object>> values) {
        return new ArrayList<>(values.call(levels));
    }
}
