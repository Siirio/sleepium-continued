package dev.lull.merged.compat.mixin.witherreincarnated;

import com.alexander.witherreincarnated.capabilities.possessed.PossessedCapability;
import com.alexander.witherreincarnated.capabilities.possessed.PossessedCapabilityProvider;
import dev.lull.merged.compat.core.WrCapCache;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Mob.class})
public abstract class MixinWrMobCapCache implements WrCapCache {
   @Unique
   private PossessedCapability sleepc$wrCap;

   @Override
   public PossessedCapability sleepc$wrCap() {
      PossessedCapability cap = this.sleepc$wrCap;
      if (cap == null) {
         cap = (PossessedCapability)((Mob)(Object)this).getCapability(PossessedCapabilityProvider.CAP).orElse(null);
         this.sleepc$wrCap = cap;
      }

      return cap;
   }
}
