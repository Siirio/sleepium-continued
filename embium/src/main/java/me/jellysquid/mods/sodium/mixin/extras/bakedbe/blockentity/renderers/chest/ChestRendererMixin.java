package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.renderers.chest;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ChestRenderer.class})
public abstract class ChestRendererMixin<T extends BlockEntity & LidBlockEntity> {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void embbe$cancelSubmit(CallbackInfo ci, @Local T be) {
      if (RenderModeManager.isBaked(be)) {
         ci.cancel();
      }
   }
}
