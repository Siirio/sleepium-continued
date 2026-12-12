package dev.lull.merged.compat.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSampler;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSampler.FloatFetcher;
import com.github.alexmodguy.alexscaves.server.level.biome.BiomeSampler.Vec3Fetcher;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {BiomeSampler.class},
   remap = false
)
public abstract class MixinBiomeSamplerTickCache {
   @Unique
   private static final Holder<Biome>[] sleepc$holders = new Holder[216];
   @Unique
   private static BiomeManager sleepc$manager;
   @Unique
   private static long sleepc$time = Long.MIN_VALUE;
   @Unique
   private static int sleepc$bx;
   @Unique
   private static int sleepc$by;
   @Unique
   private static int sleepc$bz;
   @Unique
   private static boolean sleepc$active;

   @Unique
   private static void sleepc$prepare(LevelReader level, Vec3 quartPos) {
      sleepc$active = false;
      if (CompatConfig.alexscavesBiomeSampleTickCache && level instanceof Level real && RenderSystem.isOnRenderThread()) {
         BiomeManager manager = level.getBiomeManager();
         int bx = Mth.floor(quartPos.x) - 2;
         int by = Mth.floor(quartPos.y) - 2;
         int bz = Mth.floor(quartPos.z) - 2;
         long time = real.getGameTime();
         if (manager != sleepc$manager || time != sleepc$time || bx != sleepc$bx || by != sleepc$by || bz != sleepc$bz) {
            Arrays.fill(sleepc$holders, null);
            sleepc$manager = manager;
            sleepc$time = time;
            sleepc$bx = bx;
            sleepc$by = by;
            sleepc$bz = bz;
         }

         sleepc$active = true;
      }
   }

   @Inject(
      method = {"sampleBiomesFloatQuart"},
      at = {@At("HEAD")}
   )
   private static void sleepc$prepareFloat(LevelReader level, Vec3 quartPos, FloatFetcher fetcher, CallbackInfoReturnable<Float> cir) {
      sleepc$prepare(level, quartPos);
   }

   @Inject(
      method = {"sampleBiomesVec3Quart"},
      at = {@At("HEAD")}
   )
   private static void sleepc$prepareVec(LevelReader level, Vec3 quartPos, Vec3Fetcher fetcher, CallbackInfoReturnable<Vec3> cir) {
      sleepc$prepare(level, quartPos);
   }

   @WrapOperation(
      method = {"sampleBiomesFloatQuart", "sampleBiomesVec3Quart"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/biome/BiomeManager;getNoiseBiomeAtQuart(III)Lnet/minecraft/core/Holder;",
         remap = true
      )}
   )
   private static Holder<Biome> sleepc$cachedBiome(BiomeManager manager, int x, int y, int z, Operation<Holder<Biome>> original) {
      if (sleepc$active && manager == sleepc$manager) {
         int dx = x - sleepc$bx;
         int dy = y - sleepc$by;
         int dz = z - sleepc$bz;
         if (dx >= 0 && dy >= 0 && dz >= 0 && dx < 6 && dy < 6 && dz < 6) {
            int index = (dx * 6 + dy) * 6 + dz;
            Holder<Biome> holder = sleepc$holders[index];
            if (holder == null) {
               holder = (Holder<Biome>)original.call(new Object[]{manager, x, y, z});
               sleepc$holders[index] = holder;
            }

            return holder;
         } else {
            return (Holder<Biome>)original.call(new Object[]{manager, x, y, z});
         }
      } else {
         return (Holder<Biome>)original.call(new Object[]{manager, x, y, z});
      }
   }
}
