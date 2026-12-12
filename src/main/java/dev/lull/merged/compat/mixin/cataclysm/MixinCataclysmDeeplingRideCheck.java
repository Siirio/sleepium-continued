package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.Deepling.AbstractDeepling;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(
   targets = {"com.github.L_Ender.cataclysm.entity.Deepling.AbstractDeepling$RidingCoralssus"},
   remap = false
)
public abstract class MixinCataclysmDeeplingRideCheck {
   @Shadow
   @Final
   private AbstractDeepling drowned;

   @WrapMethod(
      method = {"m_8036_"},
      require = 0
   )
   private boolean sleepc$cheapChecksFirst(Operation<Boolean> original) {
      return !CompatConfig.cataclysmDeeplingRideCheckFirst || !this.drowned.isPassenger() && this.drowned.getMoistness() > 300
         ? (Boolean)original.call(new Object[0])
         : false;
   }
}
