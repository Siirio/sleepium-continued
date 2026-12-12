package dev.lull.merged.compat.mixin.terrablender;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.TerrablenderLazyRules;
import java.util.Map.Entry;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import terrablender.worldgen.surface.NamespacedSurfaceRuleSource;

@Mixin(
   value = {NamespacedSurfaceRuleSource.class},
   remap = false
)
public abstract class MixinNamespacedSourceLazy {
   @ModifyArg(
      method = {"apply(Lnet/minecraft/world/level/levelgen/SurfaceRules$Context;)Lnet/minecraft/world/level/levelgen/SurfaceRules$SurfaceRule;"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/Set;forEach(Ljava/util/function/Consumer;)V"
      ),
      require = 0
   )
   private Consumer<Entry<String, ?>> sleepc$buildNamespacesOnUse(Consumer<Entry<String, ?>> consumer) {
      return !CompatConfig.terrablenderLazyNamespaceRules ? consumer : entry -> consumer.accept(TerrablenderLazyRules.defer(entry));
   }
}
