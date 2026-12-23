package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.optsupport.HandDepthUse;
import net.irisshaders.iris.gl.sampler.SamplerHolder;
import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.IntSupplier;

/** The half of IrisHandDepthCopyMixin that notes whether a program took the depthtex2 sampler. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.samplers.IrisSamplers", remap = false)
public abstract class IrisHandDepthSamplerMixin {
    @WrapOperation(method = "addCompositeSamplers", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/gl/sampler/SamplerHolder;addDynamicSampler(Ljava/util/function/IntSupplier;[Ljava/lang/String;)Z"))
    private static boolean sleep$note(SamplerHolder samplers, IntSupplier texture, String[] names, Operation<Boolean> add,
            @Local(argsOnly = true) RenderTargets targets) {
        boolean taken = add.call(samplers, texture, names);
        for (String name : names) {
            if (name.equals("depthtex2") && (Object) targets instanceof HandDepthUse use) use.sleep$sampled(taken);
        }
        return taken;
    }
}
