package dev.lull.leaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import java.util.function.BiPredicate;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's fluid checks make a stream and a sized map per entity per tick; the loop and the empty map give the same
 * answers. AllTheLeaks' own two allocation fixes (MIT, NOTICE.md).
 */
@Mixin(value = Entity.class, remap = false)
public abstract class EntityAllocationMixin {
    @ModifyArg(require = 0, method = "updateFluidHeightAndDoFluidPushing(Ljava/util/function/Predicate;)V",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Object2ObjectArrayMap;<init>(I)V", ordinal = 0))
    private int sleep$noRoomUntilAFluid(int capacity) {
        return 0;
    }

    @ModifyExpressionValue(require = 0, method = "isInFluidType(Ljava/util/function/BiPredicate;Z)Z",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lit/unimi/dsi/fastutil/objects/Object2DoubleMap;object2DoubleEntrySet()Lit/unimi/dsi/fastutil/objects/ObjectSet;"))
    private ObjectSet<Object2DoubleMap.Entry<FluidType>> sleep$all(ObjectSet<Object2DoubleMap.Entry<FluidType>> fluids,
            @Local(argsOnly = true) BiPredicate<FluidType, Double> test, @Cancellable CallbackInfoReturnable<Boolean> cir) {
        for (var fluid : fluids) {
            if (!test.test(fluid.getKey(), fluid.getDoubleValue())) {
                cir.setReturnValue(false);
                return fluids;
            }
        }
        cir.setReturnValue(true);
        return fluids;
    }

    @ModifyExpressionValue(require = 0, method = "isInFluidType(Ljava/util/function/BiPredicate;Z)Z",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lit/unimi/dsi/fastutil/objects/Object2DoubleMap;object2DoubleEntrySet()Lit/unimi/dsi/fastutil/objects/ObjectSet;"))
    private ObjectSet<Object2DoubleMap.Entry<FluidType>> sleep$any(ObjectSet<Object2DoubleMap.Entry<FluidType>> fluids,
            @Local(argsOnly = true) BiPredicate<FluidType, Double> test, @Cancellable CallbackInfoReturnable<Boolean> cir) {
        for (var fluid : fluids) {
            if (test.test(fluid.getKey(), fluid.getDoubleValue())) {
                cir.setReturnValue(true);
                return fluids;
            }
        }
        cir.setReturnValue(false);
        return fluids;
    }
}
