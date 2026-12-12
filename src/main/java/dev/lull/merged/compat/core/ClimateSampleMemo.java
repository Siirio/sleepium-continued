package dev.lull.merged.compat.core;

import java.lang.ref.WeakReference;
import net.minecraft.world.level.biome.Climate.TargetPoint;

public final class ClimateSampleMemo {
   private static final ThreadLocal<ClimateSampleMemo> LOCAL = ThreadLocal.withInitial(ClimateSampleMemo::new);
   private WeakReference<Object> sampler;
   private int x;
   private int y;
   private int z;
   private TargetPoint result;

   private ClimateSampleMemo() {
   }

   public static ClimateSampleMemo get() {
      return LOCAL.get();
   }

   public TargetPoint lookup(Object sampler, int x, int y, int z) {
      TargetPoint result = this.result;
      return result != null && this.x == x && this.y == y && this.z == z && this.sampler.get() == sampler ? result : null;
   }

   public void store(Object sampler, int x, int y, int z, TargetPoint result) {
      WeakReference<Object> held = this.sampler;
      if (held == null || held.get() != sampler) {
         this.sampler = new WeakReference<>(sampler);
      }

      this.x = x;
      this.y = y;
      this.z = z;
      this.result = result;
   }
}
