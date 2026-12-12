package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.entity.FloreHeadEntity;
import net.mcreator.skarriermobs.procedures.CarnifloreOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.ZombifloreOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {CarnifloreOnEntityTickUpdateProcedure.class, ZombifloreOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierFloreHostScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyCollectFloreHeads(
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
      return CompatConfig.skarriermobsNarrowRegionScans && type == Entity.class && box.getXsize() == 32.0
         ? (List)original.call(new Object[]{level, FloreHeadEntity.class, box, filter})
         : (List)original.call(new Object[]{level, type, box, filter});
   }
}
