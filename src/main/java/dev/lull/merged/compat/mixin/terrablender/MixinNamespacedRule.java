package dev.lull.merged.compat.mixin.terrablender;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CachedNamespacedRule;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules.Context;
import net.minecraft.world.level.levelgen.SurfaceRules.SurfaceRule;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   targets = {"terrablender.worldgen.surface.NamespacedSurfaceRuleSource$NamespacedRule"},
   remap = false
)
public abstract class MixinNamespacedRule implements CachedNamespacedRule {
   @Shadow
   @Final
   private Context context;
   @Shadow
   @Final
   private SurfaceRule baseRule;
   @Shadow
   @Final
   private Map<String, SurfaceRule> rules;
   @Unique
   private Holder<Biome> sleepc$cachedBiome;
   @Unique
   private SurfaceRule sleepc$cachedRule;

   @Override
   public BlockState sleepc$apply(int x, int y, int z) {
      SurfaceRule rule = this.sleepc$ruleFor(((SurfaceContextAccessor)(Object)this.context).sleepc$getBiome().get());
      BlockState state = rule == null ? null : rule.tryApply(x, y, z);
      if (state == null) {
         state = this.baseRule.tryApply(x, y, z);
      }

      return state;
   }

   @Unique
   private SurfaceRule sleepc$ruleFor(Holder<Biome> biome) {
      if (biome != this.sleepc$cachedBiome) {
         this.sleepc$cachedBiome = biome;
         ResourceKey<Biome> key = (ResourceKey<Biome>)biome.unwrapKey().orElse(null);
         this.sleepc$cachedRule = key == null ? null : this.rules.get(key.location().getNamespace());
      }

      return this.sleepc$cachedRule;
   }

   @Redirect(
      method = {"tryApply", "m_183550_"},
      require = 0,
      expect = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/core/Holder;is(Ljava/util/function/Predicate;)Z",
         remap = true
      )
   )
   private boolean sleepc$hasRule(Holder<Biome> biome, Predicate<ResourceKey<Biome>> predicate) {
      return CompatConfig.terrablenderCacheNamespaceRule ? this.sleepc$ruleFor(biome) != null : biome.is(predicate);
   }

   @Redirect(
      method = {"tryApply", "m_183550_"},
      require = 0,
      expect = 0,
      at = @At(
         value = "INVOKE",
         target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"
      )
   )
   private Object sleepc$cachedRule(Map<?, ?> rules, Object namespace) {
      return CompatConfig.terrablenderCacheNamespaceRule ? this.sleepc$cachedRule : rules.get(namespace);
   }
}
