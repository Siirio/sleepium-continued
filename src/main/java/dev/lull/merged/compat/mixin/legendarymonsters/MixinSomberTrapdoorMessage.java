package dev.lull.merged.compat.mixin.legendarymonsters;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.BeaconThrottle;
import dev.lull.merged.compat.core.PatchLog;
import net.miauczel.legendary_monsters.block.blockentity.SomberTrapdoorBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The trapdoor sends its action bar hint to a nearby player on every tick. The client keeps an action bar message for 60
 * ticks, so sending it every few ticks (default 4) shows the same text; equivalent within the interval: after the player
 * leaves the text disappears at most interval - 1 ticks earlier.
 */
@Mixin(
   value = {SomberTrapdoorBlockEntity.class},
   remap = false
)
public abstract class MixinSomberTrapdoorMessage {
   @Inject(method = {"sendBasicHotbarMessage"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void sleepc$everyFewTicks(String message, Player player, CallbackInfo ci) {
      int interval = CompatConfig.legendarymonstersSomberTrapdoorMessageInterval;
      if (interval > 1) {
         PatchLog.applied("legendarymonsters.somberTrapdoorMessageInterval", "Somber Trapdoor hints are sent every " + interval + " ticks");
         if (BeaconThrottle.skip(player.level(), ((BlockEntity)(Object)this).getBlockPos(), interval)) {
            ci.cancel();
         }
      }
   }
}
