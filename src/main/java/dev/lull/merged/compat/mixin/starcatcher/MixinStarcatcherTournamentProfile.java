package dev.lull.merged.compat.mixin.starcatcher;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"com.wdiscute.starcatcher.tournament.TournamentHandler"},
   remap = false
)
public abstract class MixinStarcatcherTournamentProfile {
   @WrapOperation(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Ljava/util/Optional;get()Ljava/lang/Object;"
      )},
      require = 0
   )
   private static Object sleepc$tolerateMissingWinnerProfile(Optional<Object> optional, Operation<Object> original) {
      return CompatConfig.starcatcherTournamentProfileFallback && optional != null && !optional.isPresent()
         ? new GameProfile(new UUID(0L, 0L), "???")
         : original.call(new Object[]{optional});
   }
}
