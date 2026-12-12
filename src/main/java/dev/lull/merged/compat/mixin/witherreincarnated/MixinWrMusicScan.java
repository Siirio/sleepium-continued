package dev.lull.merged.compat.mixin.witherreincarnated;

import com.alexander.witherreincarnated.events.HandleWitherMusicEvent;
import dev.lull.merged.compat.core.WrState;
import java.util.Collections;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   value = {HandleWitherMusicEvent.class},
   remap = false
)
public abstract class MixinWrMusicScan {
   @Redirect(
      method = {"tickMusic"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;",
         remap = true
      )
   )
   private static Iterable<Entity> sleepc$skipScanWithoutWithers(ClientLevel level) {
      return (Iterable<Entity>)(WrState.noClientWithers() ? Collections.emptyList() : level.entitiesForRendering());
   }
}
