package dev.lull.merged.compat.mixin.cosmeticarmor;

import dev.lull.merged.compat.core.CosArmorRestoreQueueHolder;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Player.class})
public abstract class MixinPlayerCosArmorQueue implements CosArmorRestoreQueueHolder {
   @Unique
   private Deque<Runnable> sleepc$cosArmorRestoreQueue;

   @Override
   public Deque<Runnable> sleepc$cosArmorRestoreQueue() {
      Deque<Runnable> queue = this.sleepc$cosArmorRestoreQueue;
      if (queue == null) {
         this.sleepc$cosArmorRestoreQueue = queue = new ArrayDeque<>();
      }

      return queue;
   }
}
