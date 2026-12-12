package dev.lull.merged.compat.core;

import net.irisshaders.iris.api.v0.IrisApi;

public final class IrisState {
   private static final IrisApi API = resolve();

   private IrisState() {
   }

   private static IrisApi resolve() {
      try {
         return IrisApi.getInstance();
      } catch (Throwable var1) {
         return null;
      }
   }

   public static boolean shadowPass() {
      if (API == null) {
         return false;
      } else {
         try {
            return API.isRenderingShadowPass();
         } catch (Throwable var1) {
            return false;
         }
      }
   }

   public static boolean shaderPackInUse() {
      if (API == null) {
         return false;
      } else {
         try {
            return API.isShaderPackInUse();
         } catch (Throwable var1) {
            return false;
         }
      }
   }
}
