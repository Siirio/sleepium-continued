package dev.lull.merged.compat.core;

import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nonnull;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;

public final class CuriosSlotCache {
   private static final AtomicInteger GENERATION = new AtomicInteger(1);

   private CuriosSlotCache() {
   }

   public static int generation() {
      return GENERATION.get();
   }

   public static void invalidate() {
      GENERATION.incrementAndGet();
   }

   public static void register() {
      MinecraftForge.EVENT_BUS.addListener(CuriosSlotCache::onAddReloadListener);
      MinecraftForge.EVENT_BUS.addListener(CuriosSlotCache::onDatapackSync);
   }

   private static void onAddReloadListener(AddReloadListenerEvent event) {
      event.addListener(new SimplePreparableReloadListener<Void>() {
         protected Void prepare(@Nonnull ResourceManager resourceManager, @Nonnull ProfilerFiller profiler) {
            return null;
         }

         protected void apply(Void unused, @Nonnull ResourceManager resourceManager, @Nonnull ProfilerFiller profiler) {
            CuriosSlotCache.invalidate();
         }
      });
   }

   private static void onDatapackSync(OnDatapackSyncEvent event) {
      invalidate();
   }
}
