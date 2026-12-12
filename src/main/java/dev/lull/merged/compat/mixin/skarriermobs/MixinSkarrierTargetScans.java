package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.procedures.BlareOnTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.BowlderOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.DangleOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.DraggerOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.EaterOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.EndoraHeadMeleeOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.EndorahHeadRangedOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.GorgerOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.QuakeOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.SlitherMatriarchOnEntityTickUpdateProcedure;
import net.mcreator.skarriermobs.procedures.WroughtOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {BlareOnTickUpdateProcedure.class, BowlderOnEntityTickUpdateProcedure.class, DangleOnEntityTickUpdateProcedure.class, DraggerOnEntityTickUpdateProcedure.class, EaterOnEntityTickUpdateProcedure.class, EndoraHeadMeleeOnEntityTickUpdateProcedure.class, EndorahHeadRangedOnEntityTickUpdateProcedure.class, GorgerOnEntityTickUpdateProcedure.class, QuakeOnEntityTickUpdateProcedure.class, SlitherMatriarchOnEntityTickUpdateProcedure.class, WroughtOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierTargetScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyTestTheCurrentTarget(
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
      if (CompatConfig.skarriermobsLeanTargetProximityScans && type == Entity.class && self instanceof Mob mob) {
         LivingEntity target = mob.getTarget();
         return target != null && target.getBoundingBox().intersects(box) ? List.of(target) : List.of();
      } else {
         return (List<Entity>)original.call(new Object[]{level, type, box, filter});
      }
   }
}
