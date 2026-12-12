package dev.lull.merged.compat.core;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

public final class JneAntidoteEffectCache {
   private static final String ANTIDOTE_EFFECT = "AntidoteEffect";
   private static final String ANTIDOTE = "Antidote";
   private static final String AWKWARD = "Awkward";
   private static final int MAX_ENTRIES = 256;
   private static final Map<String, Optional<MobEffect>> CACHE = new ConcurrentHashMap<>();

   private JneAntidoteEffectCache() {
   }

   public static MobEffect resolve(CompoundTag tag) {
      if (tag != null && tag.contains("AntidoteEffect") && !"Awkward".equals(tag.getString("Antidote"))) {
         String id = tag.getString("AntidoteEffect");
         Optional<MobEffect> cached = CACHE.get(id);
         if (cached == null) {
            ResourceLocation location = ResourceLocation.tryParse(id);
            cached = Optional.ofNullable(location == null ? null : (MobEffect)BuiltInRegistries.MOB_EFFECT.get(location));
            if (CACHE.size() < 256) {
               CACHE.put(id, cached);
            }
         }

         return cached.orElse(null);
      } else {
         return null;
      }
   }
}
