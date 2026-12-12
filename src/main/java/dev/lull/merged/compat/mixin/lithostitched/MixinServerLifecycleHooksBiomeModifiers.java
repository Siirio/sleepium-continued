package dev.lull.merged.compat.mixin.lithostitched;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {ServerLifecycleHooks.class},
   priority = 1500,
   remap = false
)
public abstract class MixinServerLifecycleHooksBiomeModifiers {
   @Unique
   private static List<BiomeModifier> sleepc$mergedSource;
   @Unique
   private static List<BiomeModifier> sleepc$merged;

   @WrapOperation(
      method = {"lambda$runModifiers$5"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/server/ServerLifecycleHooks;(Ljava/util/List;)Ljava/util/List;"
      )},
      require = 0,
      expect = 0
   )
   private static List<BiomeModifier> sleepc$reuseMergedBiomeModifiers(List<BiomeModifier> biomeModifiers, Operation<List<BiomeModifier>> original) {
      if (!CompatConfig.lithostitchedCacheBiomeModifierList) {
         return (List<BiomeModifier>)original.call(new Object[]{biomeModifiers});
      } else {
         if (sleepc$mergedSource != biomeModifiers) {
            sleepc$merged = (List<BiomeModifier>)original.call(new Object[]{biomeModifiers});
            sleepc$mergedSource = biomeModifiers;
         }

         return sleepc$merged;
      }
   }
}
