package org.embeddedt.embeddium.extras.bakedbe.compat.fancyworldanimations;

import fr.madu59.fwa.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.api.rendering.MeshingPredicatesAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BellRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;

public class FancyWorldAnimationsCompat {
   public static void init() {
      MeshingPredicatesAPI.registerPredicate(blockEntity -> {
         if (!(Boolean)SettingsManager.MOD_TOGGLE.getValue()) {
            return true;
         } else {
            BlockEntityRenderer<?> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity);
            if (renderer instanceof BellRenderer) {
               return !(Boolean)SettingsManager.BELL_STATE.getValue();
            } else {
               return renderer instanceof HangingSignRenderer ? !(Boolean)SettingsManager.HANGING_SIGN_STATE.getValue() : true;
            }
         }
      });
   }
}
