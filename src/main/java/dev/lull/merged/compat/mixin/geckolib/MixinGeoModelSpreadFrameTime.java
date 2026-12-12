package dev.lull.merged.compat.mixin.geckolib;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.core.SpreadEntityTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;

@Mixin(
   value = {GeoModel.class},
   remap = false
)
public abstract class MixinGeoModelSpreadFrameTime {
   @ModifyExpressionValue(
      method = {"handleAnimations"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Minecraft;getFrameTime()F"
      )},
      remap = true,
      require = 0
   )
   private float sleepc$heldFrameTime(float frameTime, @Local(argsOnly = true) GeoAnimatable animatable) {
      return animatable instanceof SpreadEntityTicks.Pending pending && pending.sleepc$spreadPending() ? 1.0F : frameTime;
   }
}
