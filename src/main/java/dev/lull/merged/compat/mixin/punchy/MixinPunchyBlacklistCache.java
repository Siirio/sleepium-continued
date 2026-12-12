package dev.lull.merged.compat.mixin.punchy;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import punchy.config.PunchyConfig.Data;

@Mixin(
   targets = {"punchy.config.PunchyConfig"},
   remap = false
)
public abstract class MixinPunchyBlacklistCache {
   @Shadow
   private static Data DATA;
   @Unique
   private static final Object[] sleepc$keys = new Object[8];
   @Unique
   private static final String[] sleepc$results = new String[2];
   @Unique
   private static int sleepc$next;

   @Inject(
      method = {"findBlacklistMatch"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$cachedMatch(ItemStack stack, CallbackInfoReturnable<String> cir) {
      if (CompatConfig.punchyCacheBlacklistMatch && stack != null && DATA != null) {
         Object list = DATA.itemBlacklist;
         Object tag = stack.getTag();

         for (int slot = 0; slot < 2; slot++) {
            int o = slot * 4;
            if (sleepc$keys[o] == stack && sleepc$keys[o + 1] == tag && sleepc$keys[o + 2] == DATA && sleepc$keys[o + 3] == list) {
               cir.setReturnValue(sleepc$results[slot]);
               return;
            }
         }
      }
   }

   @Inject(
      method = {"findBlacklistMatch"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$rememberMatch(ItemStack stack, CallbackInfoReturnable<String> cir) {
      if (CompatConfig.punchyCacheBlacklistMatch && stack != null && DATA != null) {
         int slot = sleepc$next;
         sleepc$next = slot ^ 1;
         int o = slot * 4;
         sleepc$keys[o] = stack;
         sleepc$keys[o + 1] = stack.getTag();
         sleepc$keys[o + 2] = DATA;
         sleepc$keys[o + 3] = DATA.itemBlacklist;
         sleepc$results[slot] = (String)cir.getReturnValue();
      }
   }
}
