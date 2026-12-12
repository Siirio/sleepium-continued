package dev.lull.merged.compat.mixin.cataclysm;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {HumanoidModel.class},
   priority = 1500
)
public abstract class MixinCataclysmArmPoseEvent {
   @TargetHandler(
      mixin = "com.github.L_Ender.cataclysm.mixin.Client.HumanoidModelMixin",
      name = "custom_poseRightArm"
   )
   @WrapMethod(
      method = {"@MixinSquared:Handler"},
      require = 0
   )
   private void sleepc$rightArmOnlyWhenUsing(LivingEntity entity, CallbackInfo ci, Operation<Void> original) {
      if (sleepc$mayPose(entity)) {
         original.call(new Object[]{entity, ci});
      }
   }

   @TargetHandler(
      mixin = "com.github.L_Ender.cataclysm.mixin.Client.HumanoidModelMixin",
      name = "custom_poseLeftArm"
   )
   @WrapMethod(
      method = {"@MixinSquared:Handler"},
      require = 0
   )
   private void sleepc$leftArmOnlyWhenUsing(LivingEntity entity, CallbackInfo ci, Operation<Void> original) {
      if (sleepc$mayPose(entity)) {
         original.call(new Object[]{entity, ci});
      }
   }

   @Unique
   private static boolean sleepc$mayPose(LivingEntity entity) {
      return !CompatConfig.cataclysmSkipIdleArmPoseEvent || entity == null || entity.isUsingItem() && !entity.getOffhandItem().isEmpty();
   }
}
