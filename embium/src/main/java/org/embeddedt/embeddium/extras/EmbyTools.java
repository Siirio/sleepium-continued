package org.embeddedt.embeddium.extras;

import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.longs.LongLongMutablePair;
import it.unimi.dsi.fastutil.longs.LongLongPair;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.fml.loading.FMLLoader;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;

public class EmbyTools {
   private static final Marker IT = MarkerManager.getMarker("Tools");
   private static final LongLongPair[] BENCHTIMES = new LongLongPair[100];
   private static int BENCH_POS = 0;

   public static <T> T getLastValue(T[] value) {
      return value[value.length - 1];
   }

   public static Pair<String, String> resourceLocationPair(String res) {
      String[] r = res.split(":");

      Pair var2;
      try {
         var2 = Pair.of(r[0], r[1]);
      } finally {
         r[0] = null;
         r[1] = null;
      }

      return var2;
   }

   public static void setValueInField(Class<?> clazz, String fieldName, Object from, Object value) {
      try {
         Field field = clazz.getField(fieldName);
         field.setAccessible(true);
         field.set(from, value);
      } catch (Exception var5) {
         SodiumExtras.LOGGER.error("Cannot set value of '{}' from {}", fieldName, clazz.getName(), var5);
      }
   }

   public static void invokeMethod(Class<?> clazz, String methodName, Object from, Object... values) {
      try {
         Class<?>[] types = new Class[values.length];

         for (int i = 0; i < types.length; i++) {
            types[i] = values[i].getClass();
         }

         Method field = clazz.getMethod(methodName, types);
         field.setAccessible(true);
         field.invoke(from, values);
      } catch (Exception var6) {
         SodiumExtras.LOGGER.error("Cannot invoke method '{}' from {}", methodName, clazz.getName(), var6);
      }
   }

   public static ChatFormatting colorByLow(int usage) {
      return usage < 9 ? ChatFormatting.DARK_RED : (usage < 16 ? ChatFormatting.RED : (usage < 30 ? ChatFormatting.GOLD : ChatFormatting.RESET));
   }

   public static ChatFormatting colorByPercent(int usage) {
      return usage >= 100 ? ChatFormatting.DARK_RED : (usage >= 90 ? ChatFormatting.RED : (usage >= 75 ? ChatFormatting.GOLD : ChatFormatting.RESET));
   }

   public static String tintByLower(int usage) {
      return (usage < 9 ? ChatFormatting.DARK_RED : (usage < 16 ? ChatFormatting.RED : (usage < 30 ? ChatFormatting.GOLD : ChatFormatting.RESET))).toString()
         + usage;
   }

   public static String tintByPercent(long usage) {
      return (usage >= 100L ? ChatFormatting.DARK_RED : (usage >= 90L ? ChatFormatting.RED : (usage >= 75L ? ChatFormatting.GOLD : ChatFormatting.RESET)))
            .toString()
         + usage;
   }

   public static boolean isWhitelisted(ResourceLocation entityOrTile, ConfigValue<List<? extends String>> configValue) {
      for (String item : (java.util.List<? extends String>)configValue.get()) {
         Pair<String, String> resLoc = resourceLocationPair(item);
         if (((String)resLoc.key()).equals(entityOrTile.getNamespace())
            && (((String)resLoc.value()).equals("*") || ((String)resLoc.value()).equals(entityOrTile.getPath()))) {
            return true;
         }
      }

      return false;
   }

   public static int getColorARGB(int a, int r, int g, int b) {
      return a << 24 | r << 16 | g << 8 | b;
   }

   public static long ramUsed() {
      return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
   }

   public static long bytesToMB(long input) {
      return input / 1024L / 1024L;
   }

   public static boolean isModInstalled(String modid) {
      return FMLLoader.getLoadingModList().getModFileById(modid) != null;
   }

   public static boolean isEntityWithinDistance(Player player, Entity entity, int maxHeight, int maxDistanceSquare) {
      if (Math.abs(player.getY() - entity.getY() - 4.0) < maxHeight) {
         double x = player.getX() - entity.getX();
         double z = player.getZ() - entity.getZ();
         return x * x + z * z < maxDistanceSquare;
      } else {
         return false;
      }
   }

   public static boolean isEntityWithinDistance(BlockPos bePos, Vec3 camVec, int maxHeight, int maxDistanceSquare) {
      if (Math.abs(bePos.getY() - camVec.y - 4.0) < maxHeight) {
         double x = bePos.getX() - camVec.x;
         double z = bePos.getZ() - camVec.z;
         return x * x + z * z < maxDistanceSquare;
      } else {
         return false;
      }
   }

   public static boolean isEntityWithinDistance(Entity entity, double cameraX, double cameraY, double cameraZ, int maxHeight, int maxDistanceSquare) {
      if (Math.abs(entity.getY() - cameraY - 4.0) < maxHeight) {
         double x = entity.getX() - cameraX;
         double z = entity.getZ() - cameraZ;
         return x * x + z * z < maxDistanceSquare;
      } else {
         return false;
      }
   }

   public static void benchStart() {
      BENCHTIMES[BENCH_POS] = new LongLongMutablePair(Util.getNanos(), -1L);
   }

   public static void benchEnd() {
      BENCHTIMES[BENCH_POS].right(Util.getNanos());
      SodiumExtras.LOGGER.debug("Current method takes RIGHT NOW {} nanoseconds", BENCHTIMES[BENCH_POS].rightLong() - BENCHTIMES[BENCH_POS].leftLong());
      if (BENCH_POS == BENCHTIMES.length - 1) {
         long totalStart = 0L;
         long totalEnd = 0L;

         for (int i = 0; i < BENCHTIMES.length; i++) {
            totalStart += BENCHTIMES[i].firstLong();
            totalEnd += BENCHTIMES[i].secondLong();
         }

         SodiumExtras.LOGGER.info("Current method takes AVG {} nanoseconds", (totalEnd - totalStart) / BENCHTIMES.length);
         BENCH_POS = 0;
      } else {
         BENCH_POS++;
      }
   }
}
