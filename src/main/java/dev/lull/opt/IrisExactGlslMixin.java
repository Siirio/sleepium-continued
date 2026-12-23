package dev.lull.opt;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.optsupport.ExactGlsl;
import java.util.HashMap;
import java.util.Map;
import net.irisshaders.iris.Iris;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies ExactGlsl's rules to composite programs as Emberlens transformed them. The transformer keeps its result and
 * hands the same map out again, so a changed source goes into a copy of it.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.transform.TransformPatcher", remap = false)
public abstract class IrisExactGlslMixin {
    @ModifyReturnValue(method = "patchComposite", at = @At("RETURN"), require = 0)
    private static Map<Enum<?>, String> sleep$exact(Map<Enum<?>, String> sources, @Local(argsOnly = true, ordinal = 0) String program) {
        if (sources == null) return null;
        for (Map.Entry<Enum<?>, String> stage : sources.entrySet()) {
            if (!"FRAGMENT".equals(stage.getKey().name())) continue;
            String patched = ExactGlsl.composite(Iris.getCurrentPackName(), program, stage.getValue());
            if (patched == stage.getValue()) return sources;
            Map<Enum<?>, String> copy = new HashMap<>(sources);
            copy.put(stage.getKey(), patched);
            return copy;
        }
        return sources;
    }
}
