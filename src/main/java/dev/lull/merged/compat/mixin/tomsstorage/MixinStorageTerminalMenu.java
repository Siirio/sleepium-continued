package dev.lull.merged.compat.mixin.tomsstorage;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tom.storagemod.gui.StorageTerminalMenu;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;
import com.tom.storagemod.util.TerminalSyncManager;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.TomsTerminalState;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The menu diffs the terminal's item map against what the client was last sent on every tick. When the map has not been
 * rebuilt since the last diff and there is no search text to send, that diff finds nothing and sends nothing, so it is left
 * out; the diff of an unchanged map also leaves the sync manager's own state unchanged.
 */
@Mixin(
   value = {StorageTerminalMenu.class},
   remap = false
)
public abstract class MixinStorageTerminalMenu {
   @Shadow
   protected StorageTerminalBlockEntity te;
   @Unique
   private int sleepc$seenVersion = -1;

   @SuppressWarnings({"rawtypes", "unchecked"})
   @WrapOperation(
      method = {"m_38946_"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/tom/storagemod/util/TerminalSyncManager;update(Ljava/util/Map;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"
      )},
      require = 0
   )
   private void sleepc$diffOnlyAfterRebuild(TerminalSyncManager sync, Map items, ServerPlayer player, Consumer extra, Operation<Void> original) {
      if (CompatConfig.tomsstorageTerminalRefreshInterval > 1 && this.te instanceof TomsTerminalState state) {
         int version = state.sleepc$itemsVersion();
         if (extra == null && version == this.sleepc$seenVersion) {
            return;
         }

         this.sleepc$seenVersion = version;
      }

      original.call(sync, items, player, extra);
   }
}
