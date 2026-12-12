package dev.lull.merged.compat.mixin.immersiveweathering;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ImmersiveWeatheringSpread;
import com.ordana.immersive_weathering.blocks.cracked.CrackSpreader;
import com.ordana.immersive_weathering.blocks.cracked.Crackable.CrackLevel;
import com.ordana.immersive_weathering.util.PatchSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(
   value = {CrackSpreader.class},
   remap = false
)
public abstract class MixinCrackSpreader implements PatchSpreader<CrackLevel> {
   public boolean getWantedWeatheringState(boolean hasTicked, BlockPos pos, Level level, int maxRecursion) {
      return !CompatConfig.immersiveweatheringFastSpread
         ? PatchSpreader.super.getWantedWeatheringState(hasTicked, pos, level, maxRecursion)
         : ImmersiveWeatheringSpread.crack(hasTicked, pos, level, maxRecursion);
   }
}
