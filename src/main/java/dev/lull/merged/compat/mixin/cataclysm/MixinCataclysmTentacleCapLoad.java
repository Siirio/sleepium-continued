package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.capabilities.TidalTentacleCapability.TentacleCapabilityImp;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(
   value = {TentacleCapabilityImp.class},
   remap = false
)
public abstract class MixinCataclysmTentacleCapLoad {
   @Shadow
   public abstract void setHasTentacle(boolean var1);

   @Shadow
   public abstract void setLastTentacleID(int var1);

   @WrapMethod(
      method = {"deserializeNBT(Lnet/minecraft/nbt/CompoundTag;)V"},
      require = 0
   )
   private void sleepc$noThrowWithoutUuid(CompoundTag nbt, Operation<Void> original) {
      if (CompatConfig.cataclysmQuietTentacleLoad && !nbt.contains("getLastTentacleUUID")) {
         this.setHasTentacle(nbt.getBoolean("hasTentacle"));
         this.setLastTentacleID(nbt.getInt("getLastTentacleID"));
      } else {
         original.call(new Object[]{nbt});
      }
   }
}
