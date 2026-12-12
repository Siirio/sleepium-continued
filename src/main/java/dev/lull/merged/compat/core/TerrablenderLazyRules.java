package dev.lull.merged.compat.core;

import com.google.common.collect.MapMaker;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceRules.Context;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import net.minecraft.world.level.levelgen.SurfaceRules.SurfaceRule;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

public final class TerrablenderLazyRules {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final String PREFIX = "net.minecraft.world.level.levelgen.SurfaceRules$";
   private static final Set<String> BRANCHES = Set.of(
      "net.minecraft.world.level.levelgen.SurfaceRules$SequenceRuleSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$TestRuleSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$NotConditionSource"
   );
   private static final Set<String> LEAVES = Set.of(
      "net.minecraft.world.level.levelgen.SurfaceRules$BlockRuleSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$Bandlands",
      "net.minecraft.world.level.levelgen.SurfaceRules$BiomeConditionSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$NoiseThresholdConditionSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$VerticalGradientConditionSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$YConditionSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$WaterConditionSource",
      "net.minecraft.world.level.levelgen.SurfaceRules$StoneDepthCheck",
      "net.minecraft.world.level.levelgen.SurfaceRules$Hole",
      "net.minecraft.world.level.levelgen.SurfaceRules$Steep",
      "net.minecraft.world.level.levelgen.SurfaceRules$Temperature",
      "net.minecraft.world.level.levelgen.SurfaceRules$AbovePreliminarySurface"
   );
   private static final Set<String> PRODUCTS = Set.of(
      "net.minecraft.world.level.levelgen.SurfaceRules$Context",
      "net.minecraft.world.level.levelgen.SurfaceRules$LazyCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$LazyXZCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$LazyYCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$SequenceRule",
      "net.minecraft.world.level.levelgen.SurfaceRules$TestRule",
      "net.minecraft.world.level.levelgen.SurfaceRules$NotCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$StateRule",
      "net.minecraft.world.level.levelgen.SurfaceRules$BiomeConditionSource$1BiomeCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$NoiseThresholdConditionSource$1NoiseThresholdCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$VerticalGradientConditionSource$1VerticalGradientCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$YConditionSource$1YCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$WaterConditionSource$1WaterCondition",
      "net.minecraft.world.level.levelgen.SurfaceRules$StoneDepthCheck$1StoneDepthCondition"
   );
   private static final Set<String> VERIFIED_MIXINS = Set.of(
      "org.embeddedt.modernfix.common.mixin.perf.optimize_surface_rules.BiomeConditionSourceMixin",
      "org.embeddedt.modernfix.common.mixin.perf.optimize_surface_rules.SurfaceRulesContextMixin",
      "org.embeddedt.modernfix.common.mixin.perf.worldgen_allocation.SurfaceRulesContextMixin",
      "org.embeddedt.modernfix.common.mixin.perf.worldgen_allocation.SurfaceRulesMixin",
      "org.embeddedt.modernfix.common.mixin.perf.worldgen_allocation.SequenceRuleMixin",
      "dev.lull.merged.compat.mixin.terrablender.SurfaceContextAccessor"
   );
   private static final ConcurrentMap<Object, Boolean> VERDICTS = new MapMaker().weakKeys().makeMap();
   private static volatile Boolean classesClean;

   private TerrablenderLazyRules() {
   }

   public static Entry<String, ?> defer(Entry<String, ?> entry) {
      return entry.getValue() instanceof RuleSource source && deferrable(source)
         ? Map.entry(entry.getKey(), new TerrablenderLazyRules.DeferredSource(source))
         : entry;
   }

   private static boolean deferrable(RuleSource source) {
      if (!classesClean()) {
         return false;
      } else {
         Boolean verdict = VERDICTS.get(source);
         if (verdict == null) {
            boolean pure;
            try {
               pure = pureTree(source, new IdentityHashMap<>(), 0);
            } catch (Throwable var4) {
               pure = false;
            }

            verdict = pure;
            VERDICTS.put(source, verdict);
         }

         return verdict;
      }
   }

   private static boolean pureTree(Object node, IdentityHashMap<Object, Boolean> seen, int depth) throws IllegalAccessException {
      if (node != null && depth <= 512) {
         if (seen.put(node, Boolean.TRUE) != null) {
            return true;
         } else {
            String name = node.getClass().getName();
            if (LEAVES.contains(name)) {
               return true;
            } else if (!BRANCHES.contains(name)) {
               return false;
            } else {
               for (Field field : node.getClass().getDeclaredFields()) {
                  if (!Modifier.isStatic(field.getModifiers())) {
                     field.setAccessible(true);
                     Object child = field.get(node);
                     if (child instanceof List) {
                        for (Object element : (List)child) {
                           if (!pureTree(element, seen, depth + 1)) {
                              return false;
                           }
                        }
                     } else if (!pureTree(child, seen, depth + 1)) {
                        return false;
                     }
                  }
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean classesClean() {
      Boolean clean = classesClean;
      if (clean != null) {
         return clean;
      } else {
         synchronized (TerrablenderLazyRules.class) {
            if (classesClean != null) {
               return classesClean;
            } else {
               String reason = null;

               try {
                  ClassLoader loader = SurfaceRules.class.getClassLoader();

                  label58:
                  for (Set<String> group : List.of(BRANCHES, LEAVES, PRODUCTS)) {
                     for (String className : group) {
                        for (Method method : Class.forName(className, false, loader).getDeclaredMethods()) {
                           MixinMerged merged = method.getAnnotation(MixinMerged.class);
                           if (merged != null && !VERIFIED_MIXINS.contains(merged.mixin())) {
                              reason = className.substring("net.minecraft.world.level.levelgen.SurfaceRules$".length()) + " carries " + merged.mixin();
                              break label58;
                           }
                        }
                     }
                  }
               } catch (Throwable var14) {
                  reason = var14.toString();
               }

               if (reason != null) {
                  LOGGER.info("Sleepium compat: TerraBlender namespaces stay built up front ({})", reason);
               }

               classesClean = reason == null;
               return classesClean;
            }
         }
      }
   }

   private static final class DeferredRule implements SurfaceRule {
      private final RuleSource source;
      private final Context context;
      private SurfaceRule built;

      private DeferredRule(RuleSource source, Context context) {
         this.source = source;
         this.context = context;
      }

      public BlockState tryApply(int x, int y, int z) {
         SurfaceRule rule = this.built;
         if (rule == null) {
            rule = (SurfaceRule)this.source.apply(this.context);
            this.built = rule;
         }

         return rule.tryApply(x, y, z);
      }
   }

   private static final class DeferredSource implements RuleSource {
      private final RuleSource source;

      private DeferredSource(RuleSource source) {
         this.source = source;
      }

      public KeyDispatchDataCodec<? extends RuleSource> codec() {
         return this.source.codec();
      }

      public SurfaceRule apply(Context context) {
         return new TerrablenderLazyRules.DeferredRule(this.source, context);
      }
   }
}
