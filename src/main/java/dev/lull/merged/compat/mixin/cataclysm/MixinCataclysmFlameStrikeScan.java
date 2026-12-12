package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.effect.Flame_Strike_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Flame_Strike_Entity.class},
   remap = false
)
public abstract class MixinCataclysmFlameStrikeScan {
   @Shadow
   private LivingEntity owner;
   @Shadow
   private UUID ownerUUID;

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45976_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      require = 0
   )
   private List<LivingEntity> sleepc$scanOnDamageTicks(Level level, Class<LivingEntity> type, AABB box, Operation<List<LivingEntity>> original) {
      return !CompatConfig.cataclysmScanOnlyOnDamageTicks || ((Entity)(Object)this).tickCount % 2 == 0 || this.owner == null && this.ownerUUID != null
         ? (List)original.call(new Object[]{level, type, box})
         : Collections.emptyList();
   }
}
