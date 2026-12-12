package dev.lull.merged.compat.mixin.punchy;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PunchyBlacklistMemo;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import punchy.compat.TaczBlacklistCompat;
import punchy.config.PunchyConfig;
import punchy.config.PunchyConfig.Data;

@Mixin(
   value = {PunchyConfig.class},
   remap = false
)
public abstract class MixinPunchyBlacklistMemo {
   @Shadow
   private static Data DATA;

   @WrapMethod(
      method = {"findBlacklistMatch"},
      require = 0
   )
   private static String sleepc$memoBlacklistMatch(ItemStack stack, Operation<String> original) {
      Data data = DATA;
      if (CompatConfig.punchyMemoBlacklistMatch
         && data != null
         && data.itemBlacklist != null
         && stack != null
         && !stack.isEmpty()
         && !TaczBlacklistCompat.isAvailable()) {
         PunchyBlacklistMemo memo = PunchyBlacklistMemo.forSource(data.itemBlacklist);
         Item item = stack.getItem();
         Object known = memo.get(item);
         if (known != null) {
            return known == PunchyBlacklistMemo.NO_MATCH ? null : (String)known;
         } else {
            String match = (String)original.call(new Object[]{stack});
            memo.put(item, match);
            return match;
         }
      } else {
         return (String)original.call(new Object[]{stack});
      }
   }
}
