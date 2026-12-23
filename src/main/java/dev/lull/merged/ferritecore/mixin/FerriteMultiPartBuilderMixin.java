package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.ferritecore.ModelCaches;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** block states whose parts are the same (predicates shared) get one model */
@Mixin(MultiPartBakedModel.Builder.class)
public abstract class FerriteMultiPartBuilderMixin {
    @WrapOperation(method = "build", at = @At(value = "NEW",
            target = "(Ljava/util/List;)Lnet/minecraft/client/resources/model/MultiPartBakedModel;"))
    private MultiPartBakedModel sleep$share(List<Pair<Predicate<BlockState>, BakedModel>> selectors,
            Operation<MultiPartBakedModel> original) {
        return ModelCaches.model(selectors, parts -> original.call(parts));
    }
}
