package dev.lull.merged.compat.core;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class ArmorPathCache {
   private static final int LIMIT = 4096;
   private static final Map<ArmorPathCache.Key, String> PATHS = new HashMap<>();
   private static final ArmorPathCache.Key PROBE = new ArmorPathCache.Key();

   private ArmorPathCache() {
   }

   public static String get(Locale locale, String format, Object[] args) {
      return !RenderSystem.isOnRenderThread() ? null : PATHS.get(PROBE.set(locale, format, args));
   }

   public static String put(Locale locale, String format, Object[] args, String path) {
      if (!RenderSystem.isOnRenderThread()) {
         return path;
      } else {
         if (PATHS.size() >= 4096) {
            PATHS.clear();
         }

         PATHS.put(new ArmorPathCache.Key().set(locale, format, (Object[])args.clone()), path);
         return path;
      }
   }

   private static final class Key {
      private Locale locale;
      private String format;
      private Object[] args;
      private int hash;

      ArmorPathCache.Key set(Locale locale, String format, Object[] args) {
         this.locale = locale;
         this.format = format;
         this.args = args;
         this.hash = (31 * Objects.hashCode(locale) + format.hashCode()) * 31 + Arrays.hashCode(args);
         return this;
      }

      @Override
      public int hashCode() {
         return this.hash;
      }

      @Override
      public boolean equals(Object other) {
         return other instanceof ArmorPathCache.Key key
            && this.hash == key.hash
            && Objects.equals(this.locale, key.locale)
            && this.format.equals(key.format)
            && Arrays.equals(this.args, key.args);
      }
   }
}
