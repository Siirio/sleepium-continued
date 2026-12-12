package dev.lull.merged.compat.mixin.balm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BlockStateKeyCache;
import net.blay09.mods.balm.common.client.rendering.AbstractCachedDynamicModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {AbstractCachedDynamicModel.class},
   remap = false
)
public abstract class MixinAbstractCachedDynamicModel {
   @WrapOperation(
      method = {"*"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;toString()Ljava/lang/String;"
      )},
      require = 0
   )
   private String sleepc$memoiseDynamicModelKey(BlockState state, Operation<String> original) {
      if (!CompatConfig.balmMemoDynamicModelKeys) {
         return (String)original.call(new Object[]{state});
      } else {
         String cached = BlockStateKeyCache.lookup(state);
         if (cached != null) {
            return cached;
         } else {
            String computed = (String)original.call(new Object[]{state});
            BlockStateKeyCache.store(state, computed);
            return computed;
         }
      }
   }
}
