package dev.lull.merged.compat.mixin.balm;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.blay09.mods.balm.api.network.ConfigReflection;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(
   value = {ConfigReflection.class},
   remap = false
)
public abstract class MixinConfigReflection {
   @Unique
   private static final Map<Class<?>, ResourceLocation> COO$IDENTIFIERS = new ConcurrentHashMap<>();

   @WrapMethod(
      method = {"getIdentifier"},
      require = 0
   )
   private static ResourceLocation sleepc$cachedIdentifier(Class<?> clazz, Operation<ResourceLocation> original) {
      if (!CompatConfig.balmCacheConfigIdentifier) {
         return (ResourceLocation)original.call(new Object[]{clazz});
      } else {
         ResourceLocation cached = COO$IDENTIFIERS.get(clazz);
         if (cached != null) {
            return cached;
         } else {
            ResourceLocation computed = (ResourceLocation)original.call(new Object[]{clazz});
            COO$IDENTIFIERS.put(clazz, computed);
            return computed;
         }
      }
   }
}
