package me.jellysquid.mods.sodium.mixin.extras.darkness;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.DimensionSpecialEffects.EndEffects;
import net.minecraft.client.renderer.DimensionSpecialEffects.NetherEffects;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.foundation.darkness.DarknessPlus;

@Mixin({DimensionSpecialEffects.class})
public class DimensionEffectsMixin {
   @Mixin({EndEffects.class})
   public static class EndMixin {
      @Inject(
         method = {"getBrightnessDependentFogColor"},
         at = {@At("RETURN")},
         cancellable = true
      )
      private void inject$brightFogColor(CallbackInfoReturnable<Vec3> cir) {
         if (EmbyConfig.darknessMode.get() != EmbyConfig.DarknessMode.OFF) {
            if (EmbyConfig.darknessOnEndCache) {
               cir.setReturnValue(DarknessPlus.getDarkFogColor((Vec3)cir.getReturnValue(), EmbyConfig.darknessEndFogBrightCache));
            }
         }
      }
   }

   @Mixin({NetherEffects.class})
   public static class NetherMixin {
      @Inject(
         method = {"getBrightnessDependentFogColor"},
         at = {@At("RETURN")},
         cancellable = true
      )
      private void inject$brightFogColor(CallbackInfoReturnable<Vec3> cir) {
         if (EmbyConfig.darknessMode.get() != EmbyConfig.DarknessMode.OFF) {
            if (EmbyConfig.darknessOnNetherCache) {
               cir.setReturnValue(DarknessPlus.getDarkFogColor((Vec3)cir.getReturnValue(), EmbyConfig.darknessNetherFogBrightCache));
            }
         }
      }
   }
}
