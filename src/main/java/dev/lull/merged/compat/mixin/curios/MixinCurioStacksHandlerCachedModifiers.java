package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CurioCachedModifierHolder;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.inventory.CurioStacksHandler;

@Mixin(
   value = {CurioStacksHandler.class},
   remap = false
)
public abstract class MixinCurioStacksHandlerCachedModifiers implements CurioCachedModifierHolder {
   @Shadow
   @Final
   private Set<AttributeModifier> cachedModifiers;
   @Unique
   private boolean sleepc$loadedCached;

   @Inject(
      method = {"addTransientModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$reappliedIsNotCached(AttributeModifier modifier, CallbackInfo ci) {
      if (CompatConfig.curiosReconcileCachedSlotModifiers) {
         this.cachedModifiers.remove(modifier);
      }
   }

   @Inject(
      method = {"deserializeNBT(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$keepLoadedCached(CompoundTag nbt, CallbackInfo ci) {
      if (CompatConfig.curiosReconcileCachedSlotModifiers && nbt.contains("CachedModifiers", 9)) {
         ListTag list = nbt.getList("CachedModifiers", 10);

         for (int i = 0; i < list.size(); i++) {
            AttributeModifier modifier = AttributeModifier.load(list.getCompound(i));
            if (modifier != null) {
               this.cachedModifiers.add(modifier);
            }
         }

         this.sleepc$loadedCached = !this.cachedModifiers.isEmpty();
      }
   }

   @Inject(
      method = {"copyModifiers(Ltop/theillusivec4/curios/api/type/inventory/ICurioStacksHandler;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$markCopiedCached(ICurioStacksHandler other, CallbackInfo ci) {
      if (CompatConfig.curiosReconcileCachedSlotModifiers) {
         this.sleepc$loadedCached = !this.cachedModifiers.isEmpty();
      }
   }

   @Override
   public boolean sleepc$skipCachedPurgeOnce() {
      if (this.sleepc$loadedCached) {
         this.sleepc$loadedCached = false;
         return true;
      } else {
         return false;
      }
   }
}
