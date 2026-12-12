package dev.lull.merged.compat.mixin.curios;

import dev.lull.merged.compat.core.CurioOwnedStacks;
import dev.lull.merged.compat.core.CurioPresenceCache;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.common.inventory.DynamicStackHandler;

@Mixin(
   value = {DynamicStackHandler.class},
   remap = false
)
public abstract class MixinDynamicStackHandlerPresence extends ItemStackHandler implements CurioOwnedStacks {
   @Unique
   private ICuriosItemHandler sleepc$curioOwner;

   @Override
   public void sleepc$setCurioOwner(ICuriosItemHandler owner) {
      this.sleepc$curioOwner = owner;
   }

   protected void onContentsChanged(int slot) {
      super.onContentsChanged(slot);
      this.sleepc$invalidateOwner();
   }

   protected void onLoad() {
      super.onLoad();
      this.sleepc$invalidateOwner();
   }

   @Inject(
      method = {"grow", "shrink"},
      at = {@At("RETURN")},
      require = 0
   )
   private void sleepc$invalidateOnResize(int amount, CallbackInfo ci) {
      this.sleepc$invalidateOwner();
   }

   @Unique
   private void sleepc$invalidateOwner() {
      if (this.sleepc$curioOwner != null) {
         CurioPresenceCache.invalidate(this.sleepc$curioOwner.getWearer());
      }
   }
}
