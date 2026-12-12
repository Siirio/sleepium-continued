package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.renderers.banner;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BannerRenderer.class})
public abstract class BannerRendererMixin {
   @Shadow
   public ModelPart flag;
   @Shadow
   public ModelPart pole;
   @Shadow
   public ModelPart bar;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void embbe$cancelSubmit(
      BannerBlockEntity bannerBlockEntity, float f, PoseStack poseStack, MultiBufferSource multiBufferSource, int i, int j, CallbackInfo ci
   ) {
      if (RenderModeManager.isBaked(bannerBlockEntity)) {
         ci.cancel();
         float g = 0.6666667F;
         boolean bl = bannerBlockEntity.getLevel() == null;
         poseStack.pushPose();
         long l;
         if (bl) {
            l = 0L;
            poseStack.translate(0.5F, 0.5F, 0.5F);
            this.pole.visible = true;
         } else {
            l = bannerBlockEntity.getLevel().getGameTime();
            BlockState blockState = bannerBlockEntity.getBlockState();
            if (blockState.getBlock() instanceof BannerBlock) {
               poseStack.translate(0.5F, 0.5F, 0.5F);
               float h = -RotationSegment.convertToDegrees((Integer)blockState.getValue(BannerBlock.ROTATION));
               poseStack.mulPose(Axis.YP.rotationDegrees(h));
               this.pole.visible = true;
            } else {
               poseStack.translate(0.5F, -0.16666667F, 0.5F);
               float h = -((Direction)blockState.getValue(WallBannerBlock.FACING)).toYRot();
               poseStack.mulPose(Axis.YP.rotationDegrees(h));
               poseStack.translate(0.0F, -0.3125F, -0.4375F);
               this.pole.visible = false;
            }
         }

         poseStack.pushPose();
         poseStack.scale(0.6666667F, -0.6666667F, -0.6666667F);
         BlockPos blockPos = bannerBlockEntity.getBlockPos();
         float k = ((float)Math.floorMod(blockPos.getX() * 7 + blockPos.getY() * 9 + blockPos.getZ() * 13 + l, 100L) + f) / 100.0F;
         this.flag.xRot = (-0.0125F + 0.01F * Mth.cos((float) (Math.PI * 2) * k)) * (float) Math.PI;
         this.flag.y = -32.0F;
         BannerRenderer.renderPatterns(poseStack, multiBufferSource, i, j, this.flag, ModelBakery.BANNER_BASE, true, bannerBlockEntity.getPatterns());
         poseStack.popPose();
         poseStack.popPose();
      }
   }
}
