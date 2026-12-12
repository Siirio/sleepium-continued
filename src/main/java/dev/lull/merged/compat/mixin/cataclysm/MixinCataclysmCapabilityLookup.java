package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.init.ModCapabilities;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CataclysmCapHolder;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(
   value = {ModCapabilities.class},
   remap = false
)
public abstract class MixinCataclysmCapabilityLookup {
   @WrapMethod(
      method = {"getCapability"},
      require = 0
   )
   private static Object sleepc$cachedCapability(Entity entity, Capability<?> capability, Operation<Object> original) {
      if (CompatConfig.cataclysmCacheCapabilities && entity instanceof CataclysmCapHolder holder && entity.isAlive()) {
         int index = sleepc$slotFor(capability);
         if (index < 0) {
            return original.call(new Object[]{entity, capability});
         } else {
            Object cached = holder.sleepc$getCataclysmCap(index);
            if (cached == CataclysmCapHolder.COO_ABSENT) {
               return null;
            } else if (cached != null) {
               return cached;
            } else {
               Object resolved = original.call(new Object[]{entity, capability});
               holder.sleepc$setCataclysmCap(index, resolved == null ? CataclysmCapHolder.COO_ABSENT : resolved);
               return resolved;
            }
         }
      } else {
         return original.call(new Object[]{entity, capability});
      }
   }

   @Unique
   private static int sleepc$slotFor(Capability<?> capability) {
      if (capability == ModCapabilities.HOOK_CAPABILITY) {
         return 0;
      } else if (capability == ModCapabilities.CHARGE_CAPABILITY) {
         return 1;
      } else if (capability == ModCapabilities.RENDER_RUSH_CAPABILITY) {
         return 2;
      } else if (capability == ModCapabilities.TENTACLE_CAPABILITY) {
         return 3;
      } else {
         return capability == ModCapabilities.PARRY_CAPABILITY ? 4 : -1;
      }
   }
}
