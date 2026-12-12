package dev.lull.merged.compat.mixin.xaerolib;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.XaeroColorCache;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.lib.client.level.block.BlockTextureColorUtils;

@Mixin(
   value = {BlockTextureColorUtils.class},
   remap = false
)
public abstract class MixinBlockTextureColorCache {
   @Inject(
      method = {"requestCachedColoursClear"},
      at = {@At("HEAD")}
   )
   private void sleepc$clearColors(CallbackInfo ci) {
      XaeroColorCache.reset();
   }

   @Inject(
      method = {"getUncachedTextureColor"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void sleepc$cachedColor(ResourceLocation identifier, boolean exceptionOnBlack, CallbackInfoReturnable<Integer> cir) {
      if (CompatConfig.xaerolibPersistBlockColors) {
         Integer color = XaeroColorCache.get(identifier, exceptionOnBlack);
         if (color != null) {
            cir.setReturnValue(color);
         }
      }
   }

   @Inject(
      method = {"getUncachedTextureColor"},
      at = {@At("RETURN")}
   )
   private void sleepc$storeColor(ResourceLocation identifier, boolean exceptionOnBlack, CallbackInfoReturnable<Integer> cir) {
      if (CompatConfig.xaerolibPersistBlockColors) {
         XaeroColorCache.put(identifier, exceptionOnBlack, cir.getReturnValueI());
      }
   }
}
