package dev.lull.merged.compat.mixin.blessfulled;

import dev.lull.merged.compat.CompatConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"org.aqutheseal.blessfulled.triggers.HurtOverlayTriggers"},
   remap = false
)
public abstract class MixinBlessfulledHurtOverlay {
   @Inject(
      method = {"shouldRenderOverlay"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$noOverlayWithoutDamageSource(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.blessfulledFixGeckolibHurtOverlay) {
         if (source == null) {
            cir.setReturnValue(false);
         }
      }
   }

   @Inject(
      method = {"renderOverlay"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipInvisibleHurtOverlay(
      LivingEntityRenderer<?, ?> renderer, LivingEntity entity, PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci
   ) {
      if (CompatConfig.blessfulledSkipInvisibleHurtOverlay) {
         if (entity == null || entity.hurtTime <= 0) {
            ci.cancel();
         }
      }
   }
}
