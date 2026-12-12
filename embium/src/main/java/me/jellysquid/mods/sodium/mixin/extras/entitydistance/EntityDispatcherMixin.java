package me.jellysquid.mods.sodium.mixin.extras.entitydistance;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.EmbyTools;
import org.embeddedt.embeddium.extras.foundation.entitydistance.IWhitelistCheck;

@Mixin({EntityRenderDispatcher.class})
public class EntityDispatcherMixin {
   @Inject(
      at = {@At("HEAD")},
      method = {"Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"},
      cancellable = true
   )
   public <E extends Entity> void inject$shouldRender(
      E entity, Frustum clippingHelper, double cameraX, double cameraY, double cameraZ, CallbackInfoReturnable<Boolean> cir
   ) {
      if (EmbyConfig.entityDistanceCullingCache) {
         if (!((IWhitelistCheck)entity.getType()).embPlus$isAllowed()
            && !EmbyTools.isEntityWithinDistance(
               entity, cameraX, cameraY, cameraZ, EmbyConfig.entityCullingDistanceYCache, EmbyConfig.entityCullingDistanceXCache
            )) {
            cir.setReturnValue(false);
         }
      }
   }
}
