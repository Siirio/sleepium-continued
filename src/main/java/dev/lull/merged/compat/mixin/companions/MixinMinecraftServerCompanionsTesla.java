package dev.lull.merged.compat.mixin.companions;

import dev.lull.merged.compat.core.CompanionsTeslaState;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MinecraftServer.class})
public abstract class MixinMinecraftServerCompanionsTesla {
   @Inject(
      method = {"tickServer"},
      at = {@At("TAIL")},
      require = 0
   )
   private void sleepc$flushCompanionsTesla(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
      CompanionsTeslaState.serverTick();
   }
}
