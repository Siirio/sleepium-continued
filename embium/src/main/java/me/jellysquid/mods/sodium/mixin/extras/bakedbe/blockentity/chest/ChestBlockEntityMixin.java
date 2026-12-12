package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.chest;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.ChestUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ChestBlockEntity.class})
public abstract class ChestBlockEntityMixin {
   @Inject(
      method = {"<init>(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"},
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
   private static void embbe$lidAnimateTick(Level level, BlockPos pos, BlockState state, ChestBlockEntity entity, Operation<Void> original) {
      original.call(new Object[]{level, pos, state, entity});
      BlockEntityExt ext = (BlockEntityExt)entity;
      if (ext.embbe$isSupported() && ext.embbe$isEnabled()) {
         ChestBlockEntity doubleChest = ChestUtil.getOtherHalf(level, pos, state);
         float openness = entity.getOpenNess(0.5F);
         if (doubleChest != null) {
            openness = Math.max(openness, doubleChest.getOpenNess(0.5F));
         }

         RenderModeManager.RenderMode mode = openness > 0.0F ? RenderModeManager.RenderMode.ENTITY : RenderModeManager.RenderMode.TERRAIN;
         RenderModeManager.setRenderModeDelayed(ext, mode, pos);
         if (doubleChest != null) {
            RenderModeManager.setRenderModeDelayed(doubleChest, mode, pos);
         }
      }
   }
}
