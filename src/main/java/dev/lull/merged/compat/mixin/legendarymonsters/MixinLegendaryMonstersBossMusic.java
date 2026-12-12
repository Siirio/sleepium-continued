package dev.lull.merged.compat.mixin.legendarymonsters;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.LmBossMusicState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"net.miauczel.legendary_monsters.entity.AnimatedMonster.OriginClasses.IAnimatedBoss"},
   remap = false
)
public abstract class MixinLegendaryMonstersBossMusic {
   @Unique
   private int sleepc$lastMusicState = -2;
   @Unique
   private int sleepc$lastMusicTick = Integer.MIN_VALUE;

   @WrapWithCondition(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/miauczel/legendary_monsters/LegendaryMonsters;sendMSGToAll(Ljava/lang/Object;)V"
      )},
      require = 0
   )
   private boolean sleepc$throttleBossMusicBroadcast(Object message) {
      int interval = CompatConfig.legendarymonstersBossMusicInterval;
      if (interval <= 1) {
         return true;
      } else {
         int state = LmBossMusicState.stateOf(message);
         int now = ((Entity)(Object)this).tickCount;
         int elapsed = now - this.sleepc$lastMusicTick;
         if (elapsed < interval && elapsed >= 0 && (state < 0 || state == this.sleepc$lastMusicState)) {
            return false;
         } else {
            this.sleepc$lastMusicState = state;
            this.sleepc$lastMusicTick = now;
            return true;
         }
      }
   }
}
