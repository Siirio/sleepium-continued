package dev.lull.merged.compat.mixin.xaerolib;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ClientTickStamp;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.lib.client.config.ClientConfigManager;
import xaero.lib.common.config.option.BuiltInProfiledConfigOptions;
import xaero.lib.common.config.option.ConfigOption;
import xaero.lib.common.config.profile.ConfigProfile;

@Mixin(
   value = {ClientConfigManager.class},
   remap = false
)
public abstract class MixinClientConfigManager {
   @Unique
   private ConfigProfile sleepc$profile;
   @Unique
   private int sleepc$profileStamp;
   @Unique
   private boolean sleepc$profileValid;
   @Unique
   private ConfigProfile sleepc$enforcementProfile;
   @Unique
   private int sleepc$enforcementStamp;
   @Unique
   private boolean sleepc$enforcementValid;
   @Unique
   private boolean sleepc$enforcementResult;

   @Inject(
      method = {"getCurrentProfile()Lxaero/lib/common/config/profile/ConfigProfile;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$serveCachedProfile(CallbackInfoReturnable<ConfigProfile> cir) {
      if (CompatConfig.xaerolibCacheConfigProfile && this.sleepc$profileValid) {
         int stamp = ClientTickStamp.currentOnRenderThread();
         if (stamp >= 0 && stamp == this.sleepc$profileStamp) {
            cir.setReturnValue(this.sleepc$profile);
         }
      }
   }

   @Inject(
      method = {"getCurrentProfile()Lxaero/lib/common/config/profile/ConfigProfile;"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$rememberProfile(CallbackInfoReturnable<ConfigProfile> cir) {
      if (CompatConfig.xaerolibCacheConfigProfile) {
         int stamp = ClientTickStamp.currentOnRenderThread();
         if (stamp >= 0) {
            this.sleepc$profile = (ConfigProfile)cir.getReturnValue();
            this.sleepc$profileStamp = stamp;
            this.sleepc$profileValid = true;
         }
      }
   }

   @Inject(
      method = {"shouldIgnoreServerEnforcement(Lxaero/lib/common/config/profile/ConfigProfile;Lxaero/lib/common/config/option/ConfigOption;)Z"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$serveCachedEnforcement(ConfigProfile config, ConfigOption<?> option, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.xaerolibCacheEnforcementCheck
         && this.sleepc$enforcementValid
         && this.sleepc$enforcementProfile == config
         && option != BuiltInProfiledConfigOptions.IGNORE_ENFORCEMENT_IF_EDITOR) {
         int stamp = ClientTickStamp.currentOnRenderThread();
         if (stamp >= 0 && stamp == this.sleepc$enforcementStamp) {
            cir.setReturnValue(this.sleepc$enforcementResult);
         }
      }
   }

   @Inject(
      method = {"shouldIgnoreServerEnforcement(Lxaero/lib/common/config/profile/ConfigProfile;Lxaero/lib/common/config/option/ConfigOption;)Z"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$rememberEnforcement(ConfigProfile config, ConfigOption<?> option, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.xaerolibCacheEnforcementCheck && option != BuiltInProfiledConfigOptions.IGNORE_ENFORCEMENT_IF_EDITOR) {
         int stamp = ClientTickStamp.currentOnRenderThread();
         if (stamp >= 0) {
            this.sleepc$enforcementProfile = config;
            this.sleepc$enforcementResult = cir.getReturnValueZ();
            this.sleepc$enforcementStamp = stamp;
            this.sleepc$enforcementValid = true;
         }
      }
   }
}
