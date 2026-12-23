package dev.lull.merged.compat.mixin.primal;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BeaconThrottle;
import dev.lull.merged.compat.core.PatchLog;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.primal.block_entity.DreamcatcherBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * serverTick first counts down the attack timer and, every 40 ticks, picks the phantom target; those parts always run. What
 * follows is a Monster search in a 16 x 10 x 16 box and a scan of 343 blocks for a bed, and that tail runs only every few
 * ticks (default 4). Equivalent within the interval: the "mob near" state and the bed flag follow the world up to
 * interval - 1 ticks later. Nothing in the tail uses the random source.
 */
@Mixin(
   value = {DreamcatcherBlockEntity.class},
   remap = false
)
public abstract class MixinDreamcatcherTick {
   @Inject(
      method = {"serverTick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_6443_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )},
      cancellable = true,
      require = 0
   )
   private static void sleepc$throttleTail(Level level, BlockPos pos, BlockState state, DreamcatcherBlockEntity dreamcatcher, CallbackInfo ci) {
      int interval = CompatConfig.primalDreamcatcherScanInterval;
      if (interval > 1) {
         PatchLog.applied("primal.throttleDreamcatcher", "dreamcatchers search for monsters and beds every " + interval + " ticks");
         if (BeaconThrottle.skip(level, pos, interval)) {
            ci.cancel();
         }
      }
   }
}
