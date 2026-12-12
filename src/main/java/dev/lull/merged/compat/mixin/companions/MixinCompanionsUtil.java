package dev.lull.merged.compat.mixin.companions;

import dev.lull.merged.compat.CompatConfig;
import dev.xylonity.companions.common.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {Util.class},
   remap = false
)
public abstract class MixinCompanionsUtil {
   @Inject(
      method = {"computePlayer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/entity/player/Player;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$fastOwnerWalk(Entity entity, CallbackInfoReturnable<Player> cir) {
      if (CompatConfig.companionsFastOwnerWalk) {
         Entity current = entity;

         for (int depth = 0; depth < 32 && current != null; depth++) {
            if (current instanceof Player player) {
               cir.setReturnValue(player);
               return;
            }

            if (current instanceof Projectile projectile) {
               current = projectile.getOwner();
            } else {
               if (!(current instanceof OwnableEntity ownable)) {
                  break;
               }

               current = ownable.getOwner();
            }
         }

         cir.setReturnValue(null);
      }
   }
}
