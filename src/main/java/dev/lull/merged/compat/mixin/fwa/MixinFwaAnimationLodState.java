package dev.lull.merged.compat.mixin.fwa;

import dev.lull.merged.compat.core.FwaLod;
import fr.madu59.fwa.anims.Animation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Animation.class},
   remap = false
)
public abstract class MixinFwaAnimationLodState implements FwaLod.State {
   @Unique
   private volatile int sleepc$state;
   @Unique
   private volatile long sleepc$changed;
   @Unique
   private volatile long sleepc$requested = -1000L;

   @Inject(
      method = {"markForRemoval"},
      at = {@At("HEAD")}
   )
   private void sleepc$removalChanged(CallbackInfo ci) {
      FwaLod.changed();
   }

   @Override
   public int sleepc$lodState() {
      return this.sleepc$state;
   }

   @Override
   public void sleepc$lodState(int state, long frame) {
      this.sleepc$state = state;
      this.sleepc$changed = frame;
   }

   @Override
   public long sleepc$lodChanged() {
      return this.sleepc$changed;
   }

   @Override
   public long sleepc$lodRequested() {
      return this.sleepc$requested;
   }

   @Override
   public void sleepc$lodRequested(long frame) {
      this.sleepc$requested = frame;
   }
}
