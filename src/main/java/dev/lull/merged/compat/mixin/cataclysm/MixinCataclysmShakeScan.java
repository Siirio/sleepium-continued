package dev.lull.merged.compat.mixin.cataclysm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CameraShakeScanCache;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"com.github.L_Ender.cataclysm.client.event.ClientEvent"},
   remap = false
)
public abstract class MixinCataclysmShakeScan {
   @WrapOperation(
      method = {"onCameraSetup"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private List<Entity> sleepc$cacheShakeScan(Level level, Class<Entity> type, AABB box, Operation<List<Entity>> original) {
      return !CompatConfig.cataclysmCacheShakeScan ? (List)original.call(new Object[]{level, type, box}) : CameraShakeScanCache.get(level, type, box, original);
   }
}
