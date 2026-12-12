package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.sign;

import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.sign.ext.SignTextExt;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({SignText.class})
public abstract class SignTextMixin implements SignTextExt {
   @Unique private static final byte UNKNOWN = 0;
   @Unique private static final byte EMPTY = 1;
   @Unique private static final byte PRESENT = 2;
   @Unique private byte hasMessage = 0;
   @Unique private byte hasFilteredMessage = 0;

   @Override
   public boolean embbe$hasMessage(LocalPlayer player) {
      boolean filtered = player.isTextFilteringEnabled();
      byte cached = filtered ? this.hasFilteredMessage : this.hasMessage;
      if (cached == 0) {
         cached = (byte)(((SignText)(Object)this).hasMessage(player) ? 2 : 1);
         if (filtered) {
            this.hasFilteredMessage = cached;
         } else {
            this.hasMessage = cached;
         }
      }

      return cached == 2;
   }
}
