package dev.lull.merged.compat.core;

import java.util.concurrent.atomic.AtomicLongArray;
import net.mehvahdjukaar.moonlight.api.util.math.colors.LABColor;
import net.mehvahdjukaar.moonlight.api.util.math.colors.RGBColor;

public final class ImmersiveWeatheringLeafTint {
   private static final int SLOTS = 1024;
   private static final int BROWN = 8213010;
   private static final LABColor BROWN_LAB = new RGBColor(8213010).asLAB();
   private static final AtomicLongArray[] CACHE = new AtomicLongArray[11];

   private ImmersiveWeatheringLeafTint() {
   }

   public static int faded(int original, int age) {
      if (age >= 0 && age < CACHE.length) {
         AtomicLongArray cache = CACHE[age];
         int slot = original * -1640531527 >>> 22 & 1023;
         long entry = cache.getOpaque(slot);
         if (entry != 0L && (int)(entry >>> 32) == original) {
            return (int)entry;
         } else {
            int color = compute(original, age);
            cache.setOpaque(slot, (long)original << 32 | color & 4294967295L);
            return color;
         }
      } else {
         return compute(original, age);
      }
   }

   public static int compute(int original, int age) {
      float percentage = age / 10.0F;
      return new RGBColor(original).asLAB().mixWith(BROWN_LAB, percentage).asRGB().toInt();
   }

   static {
      for (int i = 0; i < CACHE.length; i++) {
         CACHE[i] = new AtomicLongArray(1024);
      }
   }
}
