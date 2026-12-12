package dev.lull.merged.compat.mixin.distanthorizons;

import dev.lull.merged.compat.CompatConfig;
import com.seibel.distanthorizons.common.wrappers.block.AbstractDhTintGetter_forge;
import com.seibel.distanthorizons.common.wrappers.block.BiomeWrapper_forge;
import com.seibel.distanthorizons.core.api.internal.SharedApi;
import com.seibel.distanthorizons.core.world.AbstractDhWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {SharedApi.class},
   remap = false
)
public abstract class MixinDhSharedApi {
   @Inject(
      method = {"setDhWorld"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$dropStaleBiomeCaches(AbstractDhWorld newWorld, CallbackInfo ci) {
      if (newWorld == null && CompatConfig.distanthorizonsClearBiomeCachesOnUnload) {
         BiomeWrapper_forge.WRAPPER_BY_BIOME.clear();
         BiomeWrapper_forge.WRAPPER_BY_RESOURCE_LOCATION.clear();
         DhTintGetterBiomeHolderAccessor.sleepc$biomeByResourceString().clear();
         DhBlockBiomePairAccessor.sleepc$pairCache().clear();
         AbstractDhTintGetter_forge.clear();
      }
   }
}
