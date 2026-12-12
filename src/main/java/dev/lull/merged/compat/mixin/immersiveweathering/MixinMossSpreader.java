package dev.lull.merged.compat.mixin.immersiveweathering;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ImmersiveWeatheringSpread;
import com.ordana.immersive_weathering.blocks.mossy.MossSpreader;
import com.ordana.immersive_weathering.blocks.mossy.Mossable.MossLevel;
import com.ordana.immersive_weathering.util.PatchSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(
   value = {MossSpreader.class},
   remap = false
)
public abstract class MixinMossSpreader implements PatchSpreader<MossLevel> {
   public boolean getWantedWeatheringState(boolean hasTicked, BlockPos pos, Level level, int maxRecursion) {
      return !CompatConfig.immersiveweatheringFastSpread
         ? PatchSpreader.super.getWantedWeatheringState(hasTicked, pos, level, maxRecursion)
         : ImmersiveWeatheringSpread.moss(hasTicked, pos, level, maxRecursion);
   }
}
