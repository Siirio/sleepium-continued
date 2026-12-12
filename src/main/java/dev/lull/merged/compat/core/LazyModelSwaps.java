package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.embeddedt.modernfix.dynamicresources.DynamicBakedModelProvider;

public final class LazyModelSwaps {
   private static final Logger LOGGER = LogManager.getLogger("sleepium/compat");
   private static final String EMULATED_REGISTRY = "org.embeddedt.modernfix.forge.dynresources.ModelBakeEventHelper$EmulatedModelRegistry";
   private static final ConcurrentHashMap<ResourceLocation, LazyModelSwaps.Pending> PENDING = new ConcurrentHashMap<>();

   private LazyModelSwaps() {
   }

   public static boolean defer(Map<ResourceLocation, BakedModel> registry, ResourceLocation key, Function<BakedModel, ? extends BakedModel> factory) {
      if (CompatConfig.hexereiLazyModelSwaps && DynamicBakedModelProvider.currentInstance instanceof LazySwapHook) {
         String type = registry.getClass().getName();
         if (!"org.embeddedt.modernfix.forge.dynresources.ModelBakeEventHelper$EmulatedModelRegistry".equals(type)
            && !(registry instanceof DynamicBakedModelProvider)) {
            return false;
         } else {
            LazyModelSwaps.Pending previous = PENDING.get(key);
            if (previous != null) {
               previous.resolve();
            }

            PENDING.put(key, new LazyModelSwaps.Pending(key, registry, factory));
            return true;
         }
      } else {
         return false;
      }
   }

   public static void resolve(Object key) {
      if (!PENDING.isEmpty() && key instanceof ResourceLocation) {
         LazyModelSwaps.Pending pending = PENDING.get(key);
         if (pending != null) {
            pending.resolve();
         }
      }
   }

   public static void resolveAll(Map<?, ?> keys) {
      if (!PENDING.isEmpty()) {
         for (Object key : keys.keySet()) {
            resolve(key);
         }
      }
   }

   public static void resolveEverything() {
      if (!PENDING.isEmpty()) {
         for (LazyModelSwaps.Pending pending : new ArrayList<>(PENDING.values())) {
            pending.resolve();
         }
      }
   }

   private static final class Pending {
      private final ResourceLocation key;
      private final Map<ResourceLocation, BakedModel> registry;
      private final Function<BakedModel, ? extends BakedModel> factory;
      private boolean done;
      private boolean resolving;

      private Pending(ResourceLocation key, Map<ResourceLocation, BakedModel> registry, Function<BakedModel, ? extends BakedModel> factory) {
         this.key = key;
         this.registry = registry;
         this.factory = factory;
      }

      private void resolve() {
         synchronized (this) {
            if (!this.done && !this.resolving) {
               this.resolving = true;

               try {
                  this.registry.put(this.key, this.factory.apply(this.registry.get(this.key)));
               } catch (Throwable var8) {
                  LazyModelSwaps.LOGGER.error("Deferred model swap for {} failed", this.key, var8);
               } finally {
                  this.done = true;
                  this.resolving = false;
                  LazyModelSwaps.PENDING.remove(this.key, this);
               }
            }
         }
      }
   }
}
