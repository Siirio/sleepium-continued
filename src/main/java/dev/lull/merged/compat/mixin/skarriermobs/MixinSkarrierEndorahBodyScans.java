package dev.lull.merged.compat.mixin.skarriermobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import java.util.function.Predicate;
import net.mcreator.skarriermobs.entity.EndorahHeadMainEntity;
import net.mcreator.skarriermobs.entity.EndorahHeadMeleeEntity;
import net.mcreator.skarriermobs.entity.EndorahHeadRangedEntity;
import net.mcreator.skarriermobs.procedures.EndorahBodyOnEntityTickUpdateProcedure;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {EndorahBodyOnEntityTickUpdateProcedure.class},
   remap = false
)
public abstract class MixinSkarrierEndorahBodyScans {
   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
         ordinal = 1
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyCollectMainHeads(
      LevelAccessor level, Class<Entity> type, AABB box, Predicate<? super Entity> filter, Operation<List<Entity>> original
   ) {
      return sleepc$narrow(level, type, box, filter, original, EndorahHeadMainEntity.class);
   }

   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
         ordinal = 3
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyCollectMeleeHeads(
      LevelAccessor level, Class<Entity> type, AABB box, Predicate<? super Entity> filter, Operation<List<Entity>> original
   ) {
      return sleepc$narrow(level, type, box, filter, original, EndorahHeadMeleeEntity.class);
   }

   @WrapOperation(
      method = {"execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/LevelAccessor;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
         ordinal = 5
      )},
      remap = true,
      require = 0
   )
   private static List<Entity> sleepc$onlyCollectRangedHeads(
      LevelAccessor level, Class<Entity> type, AABB box, Predicate<? super Entity> filter, Operation<List<Entity>> original
   ) {
      return sleepc$narrow(level, type, box, filter, original, EndorahHeadRangedEntity.class);
   }

   @Unique
   private static List<Entity> sleepc$narrow(
      LevelAccessor level, Class<Entity> type, AABB box, Predicate<? super Entity> filter, Operation<List<Entity>> original, Class<?> head
   ) {
      return CompatConfig.skarriermobsNarrowRegionScans && type == Entity.class && box.getXsize() == 20.0
         ? (List)original.call(new Object[]{level, head, box, filter})
         : (List)original.call(new Object[]{level, type, box, filter});
   }
}
