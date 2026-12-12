package dev.lull.merged.compat.core;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import org.slf4j.Logger;
import terrablender.worldgen.surface.NamespacedSurfaceRuleSource;

public final class TerrablenderStackedLayers {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Codec<Map<String, RuleSource>> SOURCES = Codec.unboundedMap(Codec.STRING, RuleSource.CODEC);

   private TerrablenderStackedLayers() {
   }

   public static RuleSource dedupe(RuleSource built) {
      try {
         return dedupeOrThrow(built);
      } catch (Throwable var2) {
         LOGGER.warn("Sleepium compat: left TerraBlender surface rule layers as they are ({})", var2.toString());
         return built;
      }
   }

   private static RuleSource dedupeOrThrow(RuleSource built) {
      List<NamespacedSurfaceRuleSource> kept = new ArrayList<>();
      List<JsonElement> seen = new ArrayList<>();
      RuleSource node = built;
      int total = 0;

      while (node instanceof NamespacedSurfaceRuleSource) {
         NamespacedSurfaceRuleSource layer = (NamespacedSurfaceRuleSource)node;
         total++;
         JsonElement encoded = (JsonElement)SOURCES.encodeStart(JsonOps.INSTANCE, layer.sources()).result().orElse(null);
         if (encoded == null) {
            return built;
         }

         if (!seen.contains(encoded)) {
            seen.add(encoded);
            kept.add(layer);
         }

         node = layer.base();
      }

      if (kept.size() == total) {
         return built;
      } else {
         for (int i = kept.size() - 1; i >= 0; i--) {
            node = new NamespacedSurfaceRuleSource(node, kept.get(i).sources());
         }

         LOGGER.info(
            "Sleepium compat: TerraBlender surface rules were stacked.. {} deep from earlier world loads, {} of the layers are distinct and kept. This is a good thing do NOT worry!",
            total,
            kept.size()
         );
         return node;
      }
   }
}
