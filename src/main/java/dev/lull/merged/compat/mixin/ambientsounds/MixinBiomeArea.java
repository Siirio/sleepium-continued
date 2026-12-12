package dev.lull.merged.compat.mixin.ambientsounds;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.AmbientBiomeMatchCache;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import team.creative.ambientsounds.condition.BiomeCondition;
import team.creative.ambientsounds.environment.BiomeEnvironment.BiomeArea;

@Mixin(
   value = {BiomeArea.class},
   remap = false
)
public abstract class MixinBiomeArea {
   @Shadow
   @Final
   public Holder<Biome> biome;

   @WrapMethod(
      method = {"checkBiome"},
      require = 0
   )
   private boolean sleepc$memoBiomeMatch(BiomeCondition[] conditions, Operation<Boolean> original) {
      if (CompatConfig.ambientsoundsMemoBiomeMatch && conditions != null && Minecraft.getInstance().isSameThread()) {
         Boolean cached = AmbientBiomeMatchCache.get(conditions, this.biome);
         if (cached != null) {
            return cached;
         } else {
            boolean matched = (Boolean)original.call(new Object[]{conditions});
            AmbientBiomeMatchCache.put(conditions, this.biome, matched);
            return matched;
         }
      } else {
         return (Boolean)original.call(new Object[]{conditions});
      }
   }
}
