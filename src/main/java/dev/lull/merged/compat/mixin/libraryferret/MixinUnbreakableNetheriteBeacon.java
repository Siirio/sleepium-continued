package dev.lull.merged.compat.mixin.libraryferret;

import com.jtorleonstudios.libraryferret.blocks.UnbreakableNetheriteBeaconEntity;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BeaconThrottle;
import dev.lull.merged.compat.core.PatchLog;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The beacon looks for players in a 50 block box on every tick and gives each a 5 tick curse effect. Run every few ticks
 * (default 4) the effect is renewed before it runs out (it has 5 ticks), so a player inside the box never loses it.
 * Equivalent within the interval: a player who walks in gets it up to interval - 1 ticks later.
 */
@Mixin(
   value = {UnbreakableNetheriteBeaconEntity.class},
   remap = false
)
public abstract class MixinUnbreakableNetheriteBeacon {
   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$throttle(Level level, BlockPos pos, BlockState state, UnbreakableNetheriteBeaconEntity entity, CallbackInfo ci) {
      int interval = CompatConfig.libraryferretBeaconInterval;
      if (interval > 1 && !level.isClientSide) {
         PatchLog.applied("libraryferret.throttleBeacons", "unbreakable beacons scan for players every " + interval + " ticks");
         if (BeaconThrottle.skip(level, pos, interval)) {
            ci.cancel();
         }
      }
   }
}
