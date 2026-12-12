package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.lectern;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.util.BackportUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LecternBlockEntity.class})
public abstract class LecternBlockEntityMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci, @Local BlockState state) {
      if (Minecraft.getInstance().isSameThread()) {
         LecternBlockEntity be = (LecternBlockEntity)(Object)this;
         BlockEntityExt ext = (BlockEntityExt)be;
         ext.embbe$shouldSkipRendering(
            !BackportUtil.getValueOrElse(state, LecternBlock.HAS_BOOK, true)
               && SettingsManager.OPTIMISED_LECTERNS.getValue()
               && SettingsManager.MOD_TOGGLE.getValue()
         );
      }
   }
}
