package dev.lull.merged.compat.mixin.emf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.EmfNbtTickCache;
import it.unimi.dsi.fastutil.objects.Object2ByteOpenHashMap;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import traben.entity_model_features.models.animation.math.methods.emf.NBTMethod;
import traben.entity_model_features.models.animation.state.EMFEntityRenderState;
import traben.entity_model_features.models.animation.state.EMFState;

@Mixin(
   value = {NBTMethod.class},
   remap = false
)
public abstract class MixinNBTMethod {
   @WrapMethod(
      method = {"nbtMethodStatic"},
      require = 0
   )
   private static boolean sleepc$cachePerTick(String nbtKey, String nbtQuery, Operation<Boolean> original) {
      EMFEntityRenderState state = CompatConfig.emfCacheNbtPerTick ? EMFState.state() : null;
      if (state == null) {
         return (Boolean)original.call(new Object[]{nbtKey, nbtQuery});
      } else {
         UUID uuid = state.uuid();
         if (uuid == null) {
            return (Boolean)original.call(new Object[]{nbtKey, nbtQuery});
         } else {
            Object2ByteOpenHashMap<UUID> byEntity = EmfNbtTickCache.forQuery(nbtKey, nbtQuery);
            byte cached = byEntity.getByte(uuid);
            if (cached >= 0) {
               return cached == 1;
            } else {
               boolean result = (Boolean)original.call(new Object[]{nbtKey, nbtQuery});
               byEntity.put(uuid, (byte)(result ? 1 : 0));
               return result;
            }
         }
      }
   }
}
