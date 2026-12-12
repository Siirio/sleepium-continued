package dev.lull.merged.compat.mixin.companions;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ModEntityFilter;
import dev.xylonity.companions.common.event.CompanionsServerEvents;
import java.lang.ref.Reference;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {CompanionsServerEvents.class},
   remap = false
)
public abstract class MixinCompanionsServerEvents {
   @WrapOperation(
      method = {"onEntityJoinLevelEvent"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
      )},
      require = 0
   )
   private static Object sleepc$trackOnlyResolvableEntities(Map<Object, Object> tracker, Object key, Object value, Operation<Object> original) {
      if (CompatConfig.companionsLeanEntityTracker && value instanceof Reference<?> reference) {
         Object entity = reference.get();
         if (!(entity instanceof Player) && !ModEntityFilter.COMPANIONS.matches(entity)) {
            return null;
         }
      }

      return original.call(new Object[]{tracker, key, value});
   }
}
