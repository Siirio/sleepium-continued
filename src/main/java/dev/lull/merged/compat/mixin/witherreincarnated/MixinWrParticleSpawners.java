package dev.lull.merged.compat.mixin.witherreincarnated;

import com.alexander.witherreincarnated.events.HandleAnimationsEvent;
import com.alexander.witherreincarnated.events.ParticleSpawnersEvent;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.WrState;
import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ParticleSpawnersEvent.class},
   remap = false
)
public abstract class MixinWrParticleSpawners {
   @Redirect(
      method = {"renderGlows(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/multiplayer/ClientLevel;)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;",
         remap = true
      )
   )
   private static Iterable<Entity> sleepc$skipGlowScanWithoutWithers(ClientLevel level) {
      return (Iterable<Entity>)(WrState.noClientWithers() ? Collections.emptyList() : level.entitiesForRendering());
   }

   @Inject(
      method = {"removeParticles"},
      at = {@At("TAIL")}
   )
   private static void sleepc$forgetWorldOnLeave(ClientTickEvent event, CallbackInfo ci) {
      if (Minecraft.getInstance().level == null) {
         WrState.clientLevelGone();
         if (CompatConfig.wrFixAnimationLeak) {
            HandleAnimationsEvent.witherAnimations.clear();
         }
      }
   }
}
