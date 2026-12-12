package org.embeddedt.embeddium.extras.bakedbe.util.meshing;

import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.BlockEntityModelsManager;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import org.embeddedt.embeddium.extras.bakedbe.resources.ResourceUtil;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SectionMeshingUtil {
   private static final BlockEntityModelsManager blockEntityModelsManager = new BlockEntityModelsManager();

   public static RenderShape getCorrectedRenderShape(BlockState state, BlockEntity be, SectionPos sectionPos, RenderShape originalRenderShape) {
      if (state.hasBlockEntity() && be != null) {
         BlockEntityExt ext = (BlockEntityExt)be;
         if (ext.embbe$isSupported()) {
            RenderModeManager.updateBlockEntityOnChunkRemesh(ext, sectionPos);
            if (ext.embbe$isEnabled() && ext.embbe$renderModeDelayed() == RenderModeManager.RenderMode.TERRAIN && !ext.embbe$forceEntity()) {
               return RenderShape.MODEL;
            }
         }
      }

      return originalRenderShape;
   }

   public static BakedModel getCorrectedModel(BlockState state, BlockEntity be, BakedModel originalModel) {
      if (state.hasBlockEntity() && be != null) {
         BakedModel model = originalModel;
         BlockEntityExt ext = (BlockEntityExt)be;
         if (ext.embbe$renderModeDelayed() != RenderModeManager.RenderMode.TERRAIN || !ext.embbe$isSupported() || !ext.embbe$isEnabled() || ext.embbe$forceEntity()) {
            model = ResourceUtil.getDefaultModel(state);
         } else if (ext.embbe$hasSpecialRenderer()) {
            model = blockEntityModelsManager.getModel(state, originalModel, be);
         }

         if (model == null) {
            model = ResourceUtil.getDefaultModel(state);
         }

         return model;
      } else {
         return originalModel;
      }
   }
}
