package dev.lull.merged.compat.mixin.primal;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PatchLog;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import org.primal.server_data.ConchShellsData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every server tick Primal calls addPet for every tamed conch-shell pet, which puts the pet's position into the map and
 * marks the saved data dirty even when the position is the one already stored. A put of an equal value changes nothing in
 * the map, so when the stored GlobalPos equals the new one the call is left out; the data written to disk stays the same.
 */
@Mixin(
   value = {ConchShellsData.class},
   remap = false
)
public abstract class MixinConchShellsData {
   @Inject(method = {"addPet"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void sleepc$skipUnchanged(Entity pet, CallbackInfo ci) {
      if (CompatConfig.primalSkipUnchangedConchPet) {
         GlobalPos now = GlobalPos.of(pet.level().dimension(), pet.blockPosition());
         if (now.equals(((ConchShellsData)(Object)this).getPets().get(pet.getUUID()))) {
            PatchLog.applied("primal.skipUnchangedConchPet", "conch shell pets are written back only when their block position changed");
            ci.cancel();
         }
      }
   }
}
