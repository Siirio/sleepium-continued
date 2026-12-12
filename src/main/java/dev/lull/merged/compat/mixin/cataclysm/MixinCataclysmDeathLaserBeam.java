package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.projectile.Death_Laser_Beam_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CataclysmEmpScan;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Death_Laser_Beam_Entity.class},
   remap = false
)
public abstract class MixinCataclysmDeathLaserBeam {
   @WrapOperation(
      method = {"raytraceEntities"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45976_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      require = 0
   )
   private List<LivingEntity> sleepc$skipClientEntityScan(Level level, Class<LivingEntity> type, AABB box, Operation<List<LivingEntity>> original) {
      return CompatConfig.cataclysmSkipClientBeamEntityScan && level.isClientSide ? Collections.emptyList() : (List)original.call(new Object[]{level, type, box});
   }

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/core/BlockPos;m_121976_(IIIIII)Ljava/lang/Iterable;",
         ordinal = 1
      )},
      require = 0
   )
   private Iterable<BlockPos> sleepc$skipEmpScanWithoutEmp(int x0, int y0, int z0, int x1, int y1, int z1, Operation<Iterable<BlockPos>> original) {
      return (Iterable<BlockPos>)(CompatConfig.cataclysmSkipEmpScanWithoutEmp && !CataclysmEmpScan.mayContainEmp(((Entity)(Object)this).level(), x0, y0, z0, x1, y1, z1)
         ? Collections.emptyList()
         : (Iterable)original.call(new Object[]{x0, y0, z0, x1, y1, z1}));
   }
}
