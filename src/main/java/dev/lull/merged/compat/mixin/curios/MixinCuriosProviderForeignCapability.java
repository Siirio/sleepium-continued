package dev.lull.merged.compat.mixin.curios;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.compat.CompatConfig;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.capabilities.Capability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.type.ISlotType;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability.Provider;

@Mixin(
   value = {Provider.class},
   remap = false
)
public abstract class MixinCuriosProviderForeignCapability {
   @WrapOperation(
      method = {"getCapability"},
      at = {@At(
         value = "INVOKE",
         target = "Ltop/theillusivec4/curios/api/CuriosApi;getEntitySlots(Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Map;"
      )},
      require = 0
   )
   private Map<String, ISlotType> sleepc$skipForeignCapability(
      LivingEntity wearer, Operation<Map<String, ISlotType>> original, @Local(argsOnly = true) Capability<?> capability
   ) {
      return CompatConfig.curiosSkipForeignCapabilityLookup && capability != CuriosCapability.INVENTORY ? Map.of() : (Map)original.call(new Object[]{wearer});
   }
}
