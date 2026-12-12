package dev.lull.merged.compat.mixin.balm;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import net.blay09.mods.balm.api.network.ConfigReflection;
import net.blay09.mods.balm.common.config.AbstractBalmConfig;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(
   value = {AbstractBalmConfig.class},
   remap = false
)
public abstract class MixinAbstractBalmConfig {
   @Shadow
   @Final
   private Map<ResourceLocation, Object> activeReflectionConfigs;

   @WrapMethod(
      method = {"getActiveConfig(Ljava/lang/Class;)Ljava/lang/Object;"},
      require = 0
   )
   private <T> T sleepc$activeConfigHitFirst(Class<T> clazz, Operation<T> original) {
      if (!CompatConfig.balmCacheConfigIdentifier) {
         return (T)original.call(new Object[]{clazz});
      } else {
         Object hit = this.activeReflectionConfigs.get(ConfigReflection.getIdentifier(clazz));
         return (T)(hit != null ? hit : original.call(new Object[]{clazz}));
      }
   }
}
