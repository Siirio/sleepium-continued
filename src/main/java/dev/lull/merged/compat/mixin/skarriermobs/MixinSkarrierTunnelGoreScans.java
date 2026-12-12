package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.SkarrierScans;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.procedures.TunnelGoreOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {TunnelGoreOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierTunnelGoreScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyLookAtPlayers(
      LevelAccessor level,
      Class<Entity> type,
      AABB box,
      Predicate<? super Entity> filter,
      Operation<List<Entity>> original,
      LevelAccessor world,
      double x,
      double y,
      double z,
      Entity self
   ) {
      if (CompatConfig.skarriermobsNarrowRegionScans && type == Entity.class) {
         double size = box.getXsize();
         return size != 8.0 && size != 7.0 && size != 25.0 && size != 50.0 && size != 200.0 && size != 250.0
            ? (List)original.call(new Object[]{level, type, box, filter})
            : SkarrierScans.playersIn(level, box, filter);
      } else {
         return (List<Entity>)original.call(new Object[]{level, type, box, filter});
      }
   }
}
