package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.SkarrierScans;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.procedures.SereneOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {SereneOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierSereneScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$narrowSereneScans(
      LevelAccessor level,
      Class<?> type,
      AABB box,
      Predicate<? super Entity> filter,
      Operation<List<Entity>> original,
      LevelAccessor world,
      double x,
      double y,
      double z,
      Entity self
   ) {
      if (!CompatConfig.skarriermobsNarrowRegionScans) {
         return (List<Entity>)original.call(new Object[]{level, type, box, filter});
      } else if (type == Player.class) {
         return SkarrierScans.playersIn(level, box, filter);
      } else {
         if (type == Entity.class) {
            double size = box.getXsize();
            if (size == 64.0) {
               return (List<Entity>)original.call(new Object[]{level, Monster.class, box, filter});
            }

            if (size == 10.0) {
               return SkarrierScans.playersIn(level, box, filter);
            }
         }

         return (List<Entity>)original.call(new Object[]{level, type, box, filter});
      }
   }
}
