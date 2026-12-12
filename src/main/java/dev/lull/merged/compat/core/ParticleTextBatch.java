package dev.lull.merged.compat.core;

import net.minecraft.client.renderer.MultiBufferSource.BufferSource;

public final class ParticleTextBatch {
   private static boolean rendering;
   private static BufferSource pending;

   private ParticleTextBatch() {
   }

   public static void begin() {
      rendering = true;
   }

   public static boolean defer(BufferSource buffer) {
      if (!rendering) {
         return false;
      } else {
         if (pending != null && pending != buffer) {
            pending.endBatch();
         }

         pending = buffer;
         return true;
      }
   }

   public static void flush() {
      BufferSource buffer = pending;
      if (buffer != null) {
         pending = null;
         buffer.endBatch();
      }
   }

   public static void end() {
      rendering = false;
      flush();
   }
}
