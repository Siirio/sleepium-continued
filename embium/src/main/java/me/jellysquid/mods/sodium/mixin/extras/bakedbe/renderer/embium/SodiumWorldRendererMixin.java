package me.jellysquid.mods.sodium.mixin.extras.bakedbe.renderer.embium;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.SpecialBlockEntityRenderingManager;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {SodiumWorldRenderer.class},
   remap = false
)
public abstract class SodiumWorldRendererMixin {
   @Inject(
      method = {"renderBlockEntity"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void embbe$preventUselessExtraction(CallbackInfo ci, @Local(argsOnly = true) BlockEntity be) {
      if (SpecialBlockEntityRenderingManager.shouldSkipRendering(be)) {
         ci.cancel();
      }
   }
}
