package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.chest;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EnderChestBlockEntity.class})
public abstract class EnderChestBlockEntityMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$isSupported(Registry.isSupported("chest", be));
   }

   @WrapMethod(
      method = {"lidAnimateTick"}
   )
   private static void embbe$lidAnimateTick(Level level, BlockPos pos, BlockState state, EnderChestBlockEntity entity, Operation<Void> original) {
      original.call(new Object[]{level, pos, state, entity});
      BlockEntityExt ext = (BlockEntityExt)entity;
      if (ext.embbe$isSupported() && ext.embbe$isEnabled()) {
         if (entity.getOpenNess(0.5F) > 0.0F) {
            RenderModeManager.setRenderModeDelayed(ext, RenderModeManager.RenderMode.ENTITY, pos);
         } else {
            RenderModeManager.setRenderModeDelayed(ext, RenderModeManager.RenderMode.TERRAIN, pos);
         }
      }
   }
}
