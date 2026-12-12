package dev.lull.merged.compat.mixin.emf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.entity_model_features.utils.EMFResourceCaching;

@Mixin(
   value = {EMFResourceCaching.class},
   remap = false
)
public abstract class MixinEMFResourceCaching {
   @Unique
   private static volatile boolean sleepc$scanFailed;

   @Inject(
      method = {"clearCache"},
      at = {@At("HEAD")},
      require = 0
   )
   private static void sleepc$resetScan(CallbackInfo ci) {
      sleepc$scanFailed = false;
   }

   @Inject(
      method = {"scanPrefix"},
      at = {@At(
         value = "INVOKE",
         target = "Ltraben/entity_model_features/EMFException;recordException(Ljava/lang/Exception;)Ljava/lang/Exception;"
      )},
      require = 0
   )
   private static void sleepc$markScanFailed(CallbackInfo ci) {
      sleepc$scanFailed = true;
   }

   @WrapOperation(
      method = {"resourceExists"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/packs/resources/ResourceManager;getResource(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;",
         remap = true
      )},
      require = 0
   )
   private static Optional<Resource> sleepc$answerFromIndex(ResourceManager manager, ResourceLocation loc, Operation<Optional<Resource>> original) {
      if (CompatConfig.emfIndexedResourceExists && !sleepc$scanFailed) {
         String path = loc.getPath();
         if ((path.startsWith("emf/cem/") || path.startsWith("optifine/cem/")) && !EMFResourceCaching.RESOURCE_EXISTENCE_CACHE.containsKey(loc.toString())) {
            return Optional.empty();
         }
      }

      return (Optional<Resource>)original.call(new Object[]{manager, loc});
   }
}
