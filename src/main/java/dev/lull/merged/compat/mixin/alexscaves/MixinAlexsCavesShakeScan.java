package dev.lull.merged.compat.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.client.event.ClientEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CameraShakeScanCache;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {ClientEvents.class},
   remap = false
)
public abstract class MixinAlexsCavesShakeScan {
   @WrapOperation(
      method = {"computeCameraAngles"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/ClientLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private List<Mob> sleepc$cacheShakeScan(ClientLevel level, Class<Mob> type, AABB box, Predicate<? super Mob> filter, Operation<List<Mob>> original) {
      return !CompatConfig.alexscavesCacheShakeScan
         ? (List)original.call(new Object[]{level, type, box, filter})
         : CameraShakeScanCache.get("alexscaves", level, type, box, filter, original);
   }
}
