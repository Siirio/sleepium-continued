package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity;

import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.util.BackportUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockEntity.class})
public abstract class BlockEntityMixin {
   @Inject(
      method = {"setBlockState"},
      at = {@At("TAIL")}
   )
   private void embbe$onSetBlockState(BlockState newBlockState, CallbackInfo ci) {
      if (Minecraft.getInstance().isSameThread()) {
         BlockEntity ext = (BlockEntity)(Object)this;
         if (ext instanceof LecternBlockEntity be) {
            BlockEntityExt extx = (BlockEntityExt)be;
            boolean hasBook = newBlockState != null && BackportUtil.getValueOrElse(newBlockState, LecternBlock.HAS_BOOK, true);
            extx.embbe$shouldSkipRendering(!hasBook && SettingsManager.OPTIMISED_LECTERNS.getValue() && SettingsManager.MOD_TOGGLE.getValue());
         }

      }
   }
}
