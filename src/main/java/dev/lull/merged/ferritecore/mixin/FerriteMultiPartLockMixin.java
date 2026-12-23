package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A shared model's selector cache holds many states and chunk threads read it together; vanilla's map is not safe for
 * that (one state per model kept it small). As FerriteCore locks it (MIT, see ../LICENSE).
 */
@Mixin(MultiPartBakedModel.class)
public abstract class FerriteMultiPartLockMixin {
    @WrapOperation(method = "getSelectors", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object sleep$lockedGet(Map<?, ?> cache, Object state, Operation<Object> original) {
        synchronized (cache) {
            return original.call(cache, state);
        }
    }

    @WrapOperation(method = "getSelectors", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object sleep$lockedPut(Map<?, ?> cache, Object state, Object selectors, Operation<Object> original) {
        synchronized (cache) {
            return original.call(cache, state, selectors);
        }
    }
}
