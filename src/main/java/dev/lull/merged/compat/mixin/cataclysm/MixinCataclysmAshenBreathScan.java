package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.projectile.Ashen_Breath_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Ashen_Breath_Entity.class},
   remap = false
)
public abstract class MixinCataclysmAshenBreathScan {
   @WrapOperation(
      method = {"hitEntities"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/github/L_Ender/cataclysm/entity/projectile/Ashen_Breath_Entity;getEntityLivingBaseNearby(DDDD)Ljava/util/List;"
      )},
      require = 0
   )
   private List<LivingEntity> sleepc$scanOnDamageTicks(Ashen_Breath_Entity self, double dx, double dy, double dz, double r, Operation<List<LivingEntity>> original) {
      return CompatConfig.cataclysmScanOnlyOnDamageTicks && ((Entity)(Object)this).tickCount % 3 != 0
         ? Collections.emptyList()
         : (List)original.call(new Object[]{self, dx, dy, dz, r});
   }
}
