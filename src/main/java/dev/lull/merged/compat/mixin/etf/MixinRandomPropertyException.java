package dev.lull.merged.compat.mixin.etf;

import dev.lull.merged.compat.CompatConfig;
import org.spongepowered.asm.mixin.Mixin;
import traben.entity_texture_features.features.property_reading.properties.RandomProperty.RandomPropertyException;

@Mixin(
   value = {RandomPropertyException.class},
   remap = false
)
public abstract class MixinRandomPropertyException extends Exception {
   @Override
   public synchronized Throwable fillInStackTrace() {
      return (Throwable)(CompatConfig.etfStacklessPropertyExceptions ? this : super.fillInStackTrace());
   }
}
