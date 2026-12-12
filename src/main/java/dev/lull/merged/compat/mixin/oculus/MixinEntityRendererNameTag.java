package dev.lull.merged.compat.mixin.oculus;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.IrisState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderer.class})
public abstract class MixinEntityRendererNameTag {
   @Inject(
      method = {"renderNameTag"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$skipNameTagsInShadowPass(CallbackInfo ci) {
      if (CompatConfig.oculusSkipNameTagsInShadowPass && IrisState.shadowPass()) {
         ci.cancel();
      }
   }
}
