package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import it.unimi.dsi.fastutil.doubles.Double2DoubleFunction;
import software.bernie.geckolib.core.animation.EasingType;

public final class GeckoEasingPrimitives {
   private static final ClassValue<Boolean> OWN_LAMBDA = new ClassValue<Boolean>() {
      protected Boolean computeValue(Class<?> type) {
         return type.isHidden() && type.getNestHost() == EasingType.class;
      }
   };

   private GeckoEasingPrimitives() {
   }

   public static double apply(Double2DoubleFunction function, double value) {
      return CompatConfig.geckolibPrimitiveEasing && OWN_LAMBDA.get(function.getClass()) ? function.get(value) : (Double)function.apply(value);
   }
}
