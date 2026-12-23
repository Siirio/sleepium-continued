package dev.lull.merged.compat.mixin.tomsstorage;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PatchLog;
import dev.lull.merged.compat.core.TomsTerminalState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a storage terminal is open its menu asks for the item map every tick, which makes updateServer rebuild the map over
 * every slot of the connected inventory every tick. Here the rebuild runs at most every few ticks (default 4), and at once
 * (on the next tick, as before) after the terminal itself pulled or pushed items. Equivalent within the interval for changes
 * made by hoppers or other players: the list shown in the terminal follows them up to interval - 1 ticks later.
 */
@Mixin(
   value = {StorageTerminalBlockEntity.class},
   remap = false
)
public abstract class MixinStorageTerminalBlockEntity implements TomsTerminalState {
   @Unique
   private long sleepc$lastRebuild = Long.MIN_VALUE;
   @Unique
   private boolean sleepc$force;
   @Unique
   private int sleepc$version;

   @ModifyExpressionValue(
      method = {"updateServer"},
      at = {@At(
         value = "FIELD",
         target = "Lcom/tom/storagemod/tile/StorageTerminalBlockEntity;updateItems:Z",
         opcode = Opcodes.GETFIELD,
         ordinal = 0
      )},
      require = 0
   )
   private boolean sleepc$rebuildNotEveryTick(boolean wanted) {
      int interval = CompatConfig.tomsstorageTerminalRefreshInterval;
      if (!wanted || interval <= 1) {
         if (wanted) {
            this.sleepc$version++;
         }

         return wanted;
      }

      Level level = ((BlockEntity)(Object)this).getLevel();
      long now = level == null ? 0L : level.getGameTime();
      if (this.sleepc$force || this.sleepc$lastRebuild == Long.MIN_VALUE || now < this.sleepc$lastRebuild || now - this.sleepc$lastRebuild >= interval) {
         PatchLog.applied("tomsstorage.throttleTerminalRebuild", "open storage terminals rebuild their item list every " + interval + " ticks");
         this.sleepc$lastRebuild = now;
         this.sleepc$force = false;
         this.sleepc$version++;
         return true;
      }

      return false;
   }

   @Inject(
      method = {"pullStack(Lcom/tom/storagemod/util/StoredItemStack;J)Lcom/tom/storagemod/util/StoredItemStack;"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$forceAfterPull(com.tom.storagemod.util.StoredItemStack stack, long max, CallbackInfoReturnable<com.tom.storagemod.util.StoredItemStack> cir) {
      this.sleepc$force = true;
   }

   @Inject(
      method = {"pullStackFuzzy(Lcom/tom/storagemod/util/StoredItemStack;J)Lcom/tom/storagemod/util/StoredItemStack;"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$forceAfterFuzzyPull(com.tom.storagemod.util.StoredItemStack stack, long max, CallbackInfoReturnable<com.tom.storagemod.util.StoredItemStack> cir) {
      this.sleepc$force = true;
   }

   @Inject(
      method = {"pushStack(Lcom/tom/storagemod/util/StoredItemStack;)Lcom/tom/storagemod/util/StoredItemStack;"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$forceAfterPush(com.tom.storagemod.util.StoredItemStack stack, CallbackInfoReturnable<com.tom.storagemod.util.StoredItemStack> cir) {
      this.sleepc$force = true;
   }

   @Override
   public int sleepc$itemsVersion() {
      return this.sleepc$version;
   }
}
