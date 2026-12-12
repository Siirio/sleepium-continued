package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.renderers.skull;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SkullBlockRenderer.class})
public abstract class SkullBlockRendererMixin {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   public void embbe$cancelSubmit(CallbackInfo ci, @Local SkullBlockEntity be) {
      if (RenderModeManager.isBaked(be)) {
         ci.cancel();
      }
   }
}
