package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.client.render.item.CMItemRenderProperties;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(
   value = {CMItemRenderProperties.class},
   remap = false
)
public abstract class MixinCataclysmItemRenderer {
   @Unique
   private static BlockEntityWithoutLevelRenderer sleepc$shared;

   @WrapMethod(
      method = {"getCustomRenderer"},
      require = 0
   )
   private BlockEntityWithoutLevelRenderer sleepc$sharedRenderer(Operation<BlockEntityWithoutLevelRenderer> original) {
      if (!CompatConfig.cataclysmShareItemRenderer) {
         return (BlockEntityWithoutLevelRenderer)original.call(new Object[0]);
      } else {
         BlockEntityWithoutLevelRenderer shared = sleepc$shared;
         if (shared == null) {
            shared = (BlockEntityWithoutLevelRenderer)original.call(new Object[0]);
            if (Minecraft.getInstance().getResourceManager() instanceof ReloadableResourceManager manager) {
               manager.registerReloadListener(shared);
            }

            sleepc$shared = shared;
         }

         return shared;
      }
   }
}
