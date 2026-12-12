package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.bell;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BellBlockEntity.class})
public abstract class BellBlockEntityMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$isSupported(Registry.isSupported("bell", be));
   }

   @Inject(
      method = {"tick"},
      at = {@At("RETURN")}
   )
   private static void tick(Level level, BlockPos pos, BlockState state, BellBlockEntity entity, @Coerce Object onResonationEnd, CallbackInfo ci) {
      if (level == null || level.isClientSide()) {
         BlockEntityExt ext = (BlockEntityExt)entity;
         if (ext.embbe$isSupported() && ext.embbe$isEnabled()) {
            if (entity.shaking) {
               RenderModeManager.setRenderModeDelayed(ext, RenderModeManager.RenderMode.ENTITY, pos);
            } else {
               RenderModeManager.setRenderModeDelayed(ext, RenderModeManager.RenderMode.TERRAIN, pos);
            }
         }
      }
   }
}
