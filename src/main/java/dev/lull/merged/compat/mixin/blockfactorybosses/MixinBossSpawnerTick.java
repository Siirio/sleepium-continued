package dev.lull.merged.compat.mixin.blockfactorybosses;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BeaconThrottle;
import dev.lull.merged.compat.core.PatchLog;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.unusual.block_factorys_bosses.block.entity.BossSpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A boss spawner searches for a boss in a 33 block box and for the nearest player on every tick. Run every few ticks
 * (default 4) it does the same things; equivalent within the interval: a boss spawns or the spawner removes itself up to
 * interval - 1 ticks later. Nothing in the method uses the random source.
 */
@Mixin(
   value = {BossSpawnerBlockEntity.class},
   remap = false
)
public abstract class MixinBossSpawnerTick {
   @Inject(method = {"tick"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void sleepc$everyFewTicks(Level level, CallbackInfo ci) {
      int interval = CompatConfig.blockfactorybossesSpawnerInterval;
      if (interval > 1 && level != null && !level.isClientSide) {
         PatchLog.applied("blockfactorybosses.spawnerInterval", "boss spawners check every " + interval + " ticks");
         if (BeaconThrottle.skip(level, ((BlockEntity)(Object)this).getBlockPos(), interval)) {
            ci.cancel();
         }
      }
   }
}
