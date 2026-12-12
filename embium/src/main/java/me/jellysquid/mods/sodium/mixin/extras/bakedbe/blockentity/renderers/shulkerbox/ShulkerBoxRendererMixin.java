package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.renderers.shulkerbox;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.renderer.blockentity.ShulkerBoxRenderer;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ShulkerBoxRenderer.class})
public abstract class ShulkerBoxRendererMixin {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void embbe$cancelSubmit(CallbackInfo ci, @Local ShulkerBoxBlockEntity be) {
      if (RenderModeManager.isBaked(be)) {
         ci.cancel();
      }
   }
}
