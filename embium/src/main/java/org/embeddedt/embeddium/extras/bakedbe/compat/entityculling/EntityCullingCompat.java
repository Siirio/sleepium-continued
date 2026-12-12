package org.embeddedt.embeddium.extras.bakedbe.compat.entityculling;

import dev.tr7zw.entityculling.EntityCullingModBase;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.Minecraft;

public class EntityCullingCompat {
   public static void init() {
      Minecraft.getInstance()
         .submit(
            () -> EntityCullingModBase.instance
               .addDynamicBlockEntityWhitelist(
                  be -> !(
                     be instanceof BlockEntityExt ext
                        && (
                           !ext.embbe$isSupported()
                              || ext.embbe$renderMode() != RenderModeManager.RenderMode.TERRAIN
                              || ext.embbe$renderBoth()
                              || ext.embbe$forceEntity()
                        )
                  )
               )
         );
   }
}
