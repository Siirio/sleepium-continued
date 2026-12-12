package dev.lull.merged.compat.mixin.punchy;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PunchyMemos;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import punchy.client.render.ToolKindResolver;

@Mixin(
   value = {ToolKindResolver.class},
   remap = false
)
public abstract class MixinPunchySpearChecks {
   @WrapMethod(
      method = {"isSpearClass"},
      require = 0
   )
   private static boolean sleepc$memoSpearClass(Item item, Operation<Boolean> original) {
      if (CompatConfig.punchyMemoSpearChecks && item != null) {
         Class<?> type = item.getClass();
         Boolean known = PunchyMemos.spearClass(type);
         if (known != null) {
            return known;
         } else {
            boolean spear = (Boolean)original.call(new Object[]{item});
            PunchyMemos.rememberSpearClass(type, spear);
            return spear;
         }
      } else {
         return (Boolean)original.call(new Object[]{item});
      }
   }

   @WrapMethod(
      method = {"isSpearId"},
      require = 0
   )
   private static boolean sleepc$memoSpearId(Item item, Operation<Boolean> original) {
      if (CompatConfig.punchyMemoSpearChecks && item != null) {
         Boolean known = PunchyMemos.spearId(item);
         if (known != null) {
            return known;
         } else {
            boolean spear = (Boolean)original.call(new Object[]{item});
            PunchyMemos.rememberSpearId(item, spear);
            return spear;
         }
      } else {
         return (Boolean)original.call(new Object[]{item});
      }
   }
}
