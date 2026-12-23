package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.ferritecore.ModelCaches;
import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.multipart.KeyValueCondition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyValueCondition.class)
public abstract class FerriteKeyValueConditionMixin {
    @Shadow @Final private String key;
    @Shadow @Final private String value;

    @ModifyReturnValue(method = "getPredicate", at = @At("RETURN"))
    private Predicate<BlockState> sleep$share(Predicate<BlockState> made, StateDefinition<Block, BlockState> definition) {
        return ModelCaches.condition(definition.getProperty(key), value, made);
    }
}
