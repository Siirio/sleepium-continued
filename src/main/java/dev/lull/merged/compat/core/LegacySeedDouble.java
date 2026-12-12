package dev.lull.merged.compat.core;

public final class LegacySeedDouble {
   private LegacySeedDouble() {
   }

   public static double of(long seed) {
      long s = (seed ^ 25214903917L) & 281474976710655L;
      s = s * 25214903917L + 11L & 281474976710655L;
      int high = (int)(s >> 22);
      s = s * 25214903917L + 11L & 281474976710655L;
      int low = (int)(s >> 21);
      return (((long)high << 27) + low) * 1.110223E-16F;
   }
}
