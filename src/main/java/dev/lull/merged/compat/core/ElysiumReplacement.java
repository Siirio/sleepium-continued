package dev.lull.merged.compat.core;

import java.util.List;
import net.jadenxgamer.elysium_api.Elysium;
import net.jadenxgamer.elysium_api.impl.biome.ElysiumBiomeHelper;
import net.jadenxgamer.elysium_api.impl.biome.ElysiumBiomeHelper.BiomeReplacer;
import net.jadenxgamer.elysium_api.impl.biome_replacer.BiomeReplacerDataDriven;
import net.jadenxgamer.elysium_api.impl.registry.ElysiumRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;

public final class ElysiumReplacement {
   private static final long MULTIPLIER = 25214903917L;
   private static final long MASK = 281474976710655L;
   private static volatile ElysiumReplacement.DataDriven dataDriven;

   private ElysiumReplacement() {
   }

   public static Holder<Biome> replace(int x, int z, Holder<Biome> current, ResourceKey<LevelStem> dimension, long worldSeed, RegistryAccess access) {
      for (BiomeReplacer replacer : ElysiumBiomeHelper.biomesForDimension(dimension)) {
         if (replacer.replaceBiomes().contains(current)
            && nextDouble(seed(x / replacer.size(), z / replacer.size(), worldSeed) ^ replacer.uniqueId().hashCode()) < replacer.rarity()) {
            return access.registryOrThrow(Registries.BIOME).getHolderOrThrow(replacer.withBiome());
         }
      }

      for (BiomeReplacerDataDriven replacerx : dataDriven(access)) {
         if (replacerx.replaceBiomes().contains(current)
            && nextDouble(seed(x / replacerx.size(), z / replacerx.size(), worldSeed) ^ replacerx.uniqueId().hashCode()) < replacerx.rarity()) {
            return replacerx.withBiome();
         }
      }

      return current;
   }

   public static RegistryAccess access() {
      return Elysium.registryAccess;
   }

   private static List<BiomeReplacerDataDriven> dataDriven(RegistryAccess access) {
      ElysiumReplacement.DataDriven known = dataDriven;
      if (known == null || known.access() != access) {
         known = new ElysiumReplacement.DataDriven(access, access.registryOrThrow(ElysiumRegistries.BIOME_REPLACER).stream().toList());
         dataDriven = known;
      }

      return known.replacers();
   }

   private static long seed(int scaledX, int scaledZ, long worldSeed) {
      return (31L * scaledX + 17L ^ 37L * scaledZ + 23L ^ worldSeed) * 25214903917L;
   }

   static double nextDouble(long seed) {
      long state = (seed ^ 25214903917L) & 281474976710655L;
      state = state * 25214903917L + 11L & 281474976710655L;
      long high = state >>> 22;
      state = state * 25214903917L + 11L & 281474976710655L;
      long low = state >>> 21;
      return ((high << 27) + low) * 1.110223E-16F;
   }

   private record DataDriven(RegistryAccess access, List<BiomeReplacerDataDriven> replacers) {
   }
}
