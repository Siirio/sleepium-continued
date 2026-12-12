package dev.lull.merged.compat.mixin.terrablender;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.TerrablenderStackedLayers;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import terrablender.api.SurfaceRuleManager;

@Mixin(
   value = {SurfaceRuleManager.class},
   remap = false
)
public abstract class MixinSurfaceRuleManagerLayers {
   @ModifyReturnValue(
      method = {"getNamespacedRules"},
      at = {@At("RETURN")},
      require = 0
   )
   private static RuleSource sleepc$dropRepeatedLayers(RuleSource built) {
      return CompatConfig.terrablenderDedupeStackedLayers ? TerrablenderStackedLayers.dedupe(built) : built;
   }
}
