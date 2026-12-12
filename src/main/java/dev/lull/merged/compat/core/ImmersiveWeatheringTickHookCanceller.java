package dev.lull.merged.compat.core;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class ImmersiveWeatheringTickHookCanceller implements MixinCanceller {
   private static final Logger LOGGER = LogManager.getLogger("sleepium/compat");
   private static final String CANCELLED = "com.ordana.immersive_weathering.mixins.ServerLevelMixin";
   private static final String REPLACEMENT = "dev.lull.merged.compat.mixin.immersiveweathering.MixinServerLevelGrowthTick";
   private static Boolean replaced;

   public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
      if (!"com.ordana.immersive_weathering.mixins.ServerLevelMixin".equals(mixinClassName)) {
         return false;
      } else {
         if (replaced == null) {
            replaced = new CompatPlugin()
               .shouldApplyMixin(
                  "net.minecraft.server.level.ServerLevel", "dev.lull.merged.compat.mixin.immersiveweathering.MixinServerLevelGrowthTick"
               );
            if (replaced) {
               LOGGER.info("Replacing {} with an allocation free random tick hook", "com.ordana.immersive_weathering.mixins.ServerLevelMixin");
            }
         }

         return replaced;
      }
   }
}
