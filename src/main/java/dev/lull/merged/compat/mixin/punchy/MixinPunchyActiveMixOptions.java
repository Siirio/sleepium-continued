package dev.lull.merged.compat.mixin.punchy;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PunchyMemos;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import punchy.config.PunchyTuningConfig;

@Mixin(
   value = {PunchyTuningConfig.class},
   remap = false
)
public abstract class MixinPunchyActiveMixOptions {
   @Shadow
   private static List<String> cachedSelectedResourcePackIdsHighToLow;
   @Shadow
   private static ResourceManager cachedSelectedResourcePackResourceManager;

   @WrapMethod(
      method = {"getActiveMixPackOptionIds"},
      require = 0
   )
   private static Set<String> sleepc$memoActiveOptions(Operation<Set<String>> original) {
      if (!CompatConfig.punchyMemoActiveMixOptions) {
         return (Set<String>)original.call(new Object[0]);
      } else {
         List<String> selected = cachedSelectedResourcePackIdsHighToLow;
         Minecraft client = Minecraft.getInstance();
         if (selected != null && client != null && cachedSelectedResourcePackResourceManager == client.getResourceManager()) {
            Set<String> known = PunchyMemos.activeOptions(selected);
            if (known != null) {
               return known;
            } else {
               Set<String> built = (Set<String>)original.call(new Object[0]);
               PunchyMemos.rememberActiveOptions(selected, built);
               return built;
            }
         } else {
            return (Set<String>)original.call(new Object[0]);
         }
      }
   }
}
