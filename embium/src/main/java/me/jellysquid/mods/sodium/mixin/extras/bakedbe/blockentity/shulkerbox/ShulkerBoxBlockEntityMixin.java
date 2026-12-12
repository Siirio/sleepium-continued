package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.shulkerbox;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity.AnimationStatus;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ShulkerBoxBlockEntity.class})
public abstract class ShulkerBoxBlockEntityMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$isSupported(Registry.isSupported("shulker_box", be));
   }

   @Inject(
      method = {"updateAnimation"},
      at = {@At("RETURN")}
   )
   public void embbe$updateAnimation(Level level, BlockPos pos, BlockState blockState, CallbackInfo ci) {
      ShulkerBoxBlockEntity be = (ShulkerBoxBlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      if (ext.embbe$isSupported() && ext.embbe$isEnabled()) {
         if (be.getAnimationStatus() != AnimationStatus.CLOSED) {
            RenderModeManager.setRenderModeDelayed(be, RenderModeManager.RenderMode.ENTITY, be.getBlockPos());
         } else {
            RenderModeManager.setRenderModeDelayed(be, RenderModeManager.RenderMode.TERRAIN, be.getBlockPos());
         }
      }
   }
}
