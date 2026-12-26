package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.StateCollector;
import java.util.Map;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Faster block state creation (ModernFix's state_definition_construct, which it only turns on beside FerriteCore's mod
 * id): vanilla hashes every state's values into a map that the built-in neighbour tables never look into. Ordinal 1 is
 * that map; ordinal 0 is the constructor's own map of properties.
 */
@Mixin(StateDefinition.class)
public abstract class FerriteStateDefinitionMixin {
    @ModifyVariable(method = "<init>", at = @At(value = "STORE", ordinal = 0), ordinal = 1, require = 0)
    private Map<Object, Object> sleep$collect(Map<Object, Object> states) {
        return new StateCollector<>();
    }
}
