package dev.lull.opt;

import com.google.common.collect.EvictingQueue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.particlecore.ParticleLimits;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.function.Function;

/** ParticleCoreRenderMixin's particle count: a number other than vanilla's 16384 replaces the per-type queue's size. */
@Mixin(ParticleEngine.class)
public abstract class ParticleCoreEngineMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", remap = false,
            target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object sleep$queue(Map<Object, Object> queues, Object type, Function<Object, Object> create, Operation<Object> original) {
        Function<Object, Object> sized = ParticleLimits.MAX == ParticleLimits.VANILLA_MAX ? create : key -> EvictingQueue.create(ParticleLimits.MAX);
        return original.call(queues, type, sized);
    }
}
