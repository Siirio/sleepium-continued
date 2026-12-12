package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.projectile.Mini_Abyss_Blast_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Mini_Abyss_Blast_Entity.class},
   remap = false
)
public abstract class MixinCataclysmMiniAbyssBlast {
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
}
