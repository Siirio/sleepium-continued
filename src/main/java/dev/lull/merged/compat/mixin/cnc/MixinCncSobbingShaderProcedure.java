package dev.lull.merged.compat.mixin.cnc;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"net.imasillylittleguy.cnc.procedures.SobbingShaderProcedure"},
   remap = false
)
public abstract class MixinCncSobbingShaderProcedure {
   @Unique
   private static boolean sleepc$loadedByCnc;

   @Inject(
      method = {"onPlayerTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$localPlayerOnly(PlayerTickEvent event, CallbackInfo ci) {
      if (CompatConfig.cncFixSobbingShaderStomp && event != null && event.player != null) {
         if (!event.player.level().isClientSide()) {
            ci.cancel();
         } else {
            if (event.player != Minecraft.getInstance().player) {
               ci.cancel();
            }
         }
      }
   }

   @WrapOperation(
      method = {"execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;loadEffect(Lnet/minecraft/resources/ResourceLocation;)V",
         remap = true
      )},
      remap = true,
      require = 0
   )
   private static void sleepc$rememberOurEffect(GameRenderer renderer, ResourceLocation effect, Operation<Void> original) {
      original.call(new Object[]{renderer, effect});
      sleepc$loadedByCnc = true;
   }

   @WrapWithCondition(
      method = {"execute(Lnet/minecraftforge/eventbus/api/Event;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;shutdownEffect()V",
         remap = true
      )},
      remap = true,
      require = 0
   )
   private static boolean sleepc$onlyShutDownOurEffect(GameRenderer renderer) {
      if (!CompatConfig.cncFixSobbingShaderStomp) {
         return true;
      } else if (!sleepc$loadedByCnc) {
         return false;
      } else {
         sleepc$loadedByCnc = false;
         return true;
      }
   }
}
