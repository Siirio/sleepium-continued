package me.jellysquid.mods.sodium.mixin.extras.bakedbe.resources;

import org.embeddedt.embeddium.extras.bakedbe.compat.blacklist.Blacklist;
import org.embeddedt.embeddium.extras.bakedbe.resources.ResourceUtil;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ModelManager.class})
public abstract class ModelManagerMixin {
   @Inject(
      method = {"apply"},
      at = {@At("TAIL")}
   )
   private void embbe$onTextureReloadComplete(CallbackInfo ci) {
      ResourceUtil.clearCache();
      Blacklist.load();
   }
}
