package me.jellysquid.mods.sodium.mixin.extras.entitydistance;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.EmbyTools;
import org.embeddedt.embeddium.extras.foundation.entitydistance.IWhitelistCheck;

@Mixin({BlockEntityRenderDispatcher.class})
public class TileDispatcherMixin {
   @Shadow
   public Camera camera;

   @Inject(
      at = {@At("HEAD")},
      method = {"Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"},
      cancellable = true
   )
   public <E extends BlockEntity> void render(E tile, float val, PoseStack matrix, MultiBufferSource bufferSource, CallbackInfo ci) {
      if (EmbyConfig.tileEntityDistanceCullingCache) {
         if (!((IWhitelistCheck)tile.getType()).embPlus$isAllowed()
            && !EmbyTools.isEntityWithinDistance(
               tile.getBlockPos(), this.camera.getPosition(), EmbyConfig.tileEntityCullingDistanceYCache, EmbyConfig.tileEntityCullingDistanceXCache
            )) {
            ci.cancel();
         }
      }
   }
}
