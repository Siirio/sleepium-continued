package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.SkarrierScans;
import dev.lull.merged.compat.core.SkarrierTags;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.procedures.FloreHeadOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {FloreHeadOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierFloreHeadScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$narrowFloreHeadScans(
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
      if (type == Entity.class) {
         double size = box.getXsize();
         if (size == 2.0 && CompatConfig.skarriermobsLeanTargetProximityScans) {
            return SkarrierScans.targetIn(self, box, filter);
         }

         if (size == 32.0 && CompatConfig.skarriermobsNarrowRegionScans) {
            return (List<Entity>)original.call(new Object[]{level, type, box, SkarrierScans.tagged(SkarrierTags.FLORE_HEAD_HOST, filter)});
         }
      }

      return (List<Entity>)original.call(new Object[]{level, type, box, filter});
   }
}
