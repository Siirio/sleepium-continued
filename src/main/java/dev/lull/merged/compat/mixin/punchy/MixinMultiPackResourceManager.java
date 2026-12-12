package dev.lull.merged.compat.mixin.punchy;

import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MultiPackResourceManager.class})
public abstract class MixinMultiPackResourceManager {
   @Unique
   private static final int sleepc$MISS_LIMIT = 16384;
   @Unique
   private Set<ResourceLocation> sleepc$knownMisses;

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$initMissCache(PackType packType, List<PackResources> packs, CallbackInfo ci) {
      this.sleepc$knownMisses = ConcurrentHashMap.newKeySet();
   }

   @Inject(
      method = {"getResourceStack"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$serveKnownMiss(ResourceLocation location, CallbackInfoReturnable<List<Resource>> cir) {
      Set<ResourceLocation> misses = this.sleepc$knownMisses;
      if (CompatConfig.punchyCacheResourceStackMisses && misses != null) {
         if (misses.contains(location)) {
            cir.setReturnValue(List.of());
         }
      }
   }

   @Inject(
      method = {"getResourceStack"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$recordMiss(ResourceLocation location, CallbackInfoReturnable<List<Resource>> cir) {
      Set<ResourceLocation> misses = this.sleepc$knownMisses;
      if (CompatConfig.punchyCacheResourceStackMisses && misses != null) {
         List<Resource> result = (List<Resource>)cir.getReturnValue();
         if (result != null && result.isEmpty() && misses.size() < 16384) {
            misses.add(location);
         }
      }
   }
}
