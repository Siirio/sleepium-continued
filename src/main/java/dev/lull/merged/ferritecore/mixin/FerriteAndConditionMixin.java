package dev.lull.merged.ferritecore.mixin;

import dev.lull.merged.ferritecore.ModelCaches;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.multipart.AndCondition;
import net.minecraft.client.renderer.block.model.multipart.Condition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AndCondition.class)
public abstract class FerriteAndConditionMixin {
    @Shadow @Final private Iterable<? extends Condition> conditions;

    @Inject(method = "getPredicate", at = @At("HEAD"), cancellable = true)
    private void sleep$share(StateDefinition<Block, BlockState> definition, CallbackInfoReturnable<Predicate<BlockState>> cir) {
        List<Predicate<BlockState>> parts = new ArrayList<>();
        for (Condition condition : conditions) parts.add(condition.getPredicate(definition));
        cir.setReturnValue(ModelCaches.allOf(parts));
    }
}
