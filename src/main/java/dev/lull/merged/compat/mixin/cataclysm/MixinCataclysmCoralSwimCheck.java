package dev.lull.merged.compat.mixin.cataclysm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"com.github.L_Ender.cataclysm.entity.Deepling.Coral_Golem_Entity", "com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.Coralssus_Entity"},
   remap = false
)
public abstract class MixinCataclysmCoralSwimCheck {
   @Shadow(
      remap = false
   )
   public abstract boolean getSwim();

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45756_(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z",
         ordinal = 0
      )},
      require = 0
   )
   private boolean sleepc$swimBranch(Level level, Entity self, AABB box, Operation<Boolean> original) {
      return CompatConfig.cataclysmSwimCheckFirst && this.getSwim() ? false : (Boolean)original.call(new Object[]{level, self, box});
   }

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45756_(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z",
         ordinal = 1
      )},
      require = 0
   )
   private boolean sleepc$walkBranch(Level level, Entity self, AABB box, Operation<Boolean> original) {
      return CompatConfig.cataclysmSwimCheckFirst && !this.getSwim() ? false : (Boolean)original.call(new Object[]{level, self, box});
   }
}
