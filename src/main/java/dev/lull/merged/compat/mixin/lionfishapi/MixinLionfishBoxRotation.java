package dev.lull.merged.compat.mixin.lionfishapi;

import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import com.mojang.math.Axis;
import dev.lull.merged.compat.CompatConfig;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {AdvancedModelBox.class},
   remap = false
)
public abstract class MixinLionfishBoxRotation {
   @Unique
   private static final Quaternionf sleepc$rotation = new Quaternionf();

   @Redirect(
      method = {"translateAndRotate"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;m_252961_(F)Lorg/joml/Quaternionf;"
      ),
      require = 0
   )
   private Quaternionf sleepc$reuseRotation(Axis axis, float angle) {
      if (CompatConfig.lionfishapiReuseBoxRotations) {
         if (axis == Axis.ZP) {
            return sleepc$rotation.rotationZ(angle);
         }

         if (axis == Axis.YP) {
            return sleepc$rotation.rotationY(angle);
         }

         if (axis == Axis.XP) {
            return sleepc$rotation.rotationX(angle);
         }
      }

      return axis.rotation(angle);
   }
}
