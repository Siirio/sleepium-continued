package dev.lull.merged.compat.mixin.terrablender;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CachedNamespacedRule;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.SurfaceRules.SurfaceRule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({SurfaceSystem.class})
public abstract class MixinSurfaceSystemNamespacedRule {
   @Redirect(
      method = {"buildSurface"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/SurfaceRules$SurfaceRule;tryApply(III)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState sleepc$cachedNamespaceRule(SurfaceRule rule, int x, int y, int z) {
      return CompatConfig.terrablenderCacheNamespaceRule && rule instanceof CachedNamespacedRule cached ? cached.sleepc$apply(x, y, z) : rule.tryApply(x, y, z);
   }
}
