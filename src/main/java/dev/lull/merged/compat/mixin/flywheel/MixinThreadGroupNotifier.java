package dev.lull.merged.compat.mixin.flywheel;

import dev.lull.merged.compat.core.ParkingNotifier;
import dev.engine_room.flywheel.impl.task.ThreadGroupNotifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(
   value = {ThreadGroupNotifier.class},
   remap = false
)
public abstract class MixinThreadGroupNotifier implements ParkingNotifier.Holder {
   @Unique
   private final ParkingNotifier sleepc$parking = new ParkingNotifier();

   @Override
   public ParkingNotifier sleepc$parking() {
      return this.sleepc$parking;
   }
}
