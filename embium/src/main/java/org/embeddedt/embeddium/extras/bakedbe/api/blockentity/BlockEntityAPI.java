package org.embeddedt.embeddium.extras.bakedbe.api.blockentity;

import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import net.minecraft.world.level.block.entity.BlockEntity;

public class BlockEntityAPI {
   public void addSpecialRenderer(BlockEntity be) {
      if (be instanceof BlockEntityExt ext) {
         ext.embbe$hasSpecialRenderer(true);
      }
   }
}
