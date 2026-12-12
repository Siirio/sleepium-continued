package org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.model.BlockEntityStateModel;
import org.embeddedt.embeddium.extras.bakedbe.model.CompositeBlockStateModel;
import org.embeddedt.embeddium.extras.bakedbe.registry.MaterialGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelLayerLocationGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelBuilderGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.TransformationGetter;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import org.embeddedt.embeddium.extras.bakedbe.resources.ResourceUtil;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class BlockEntityModelsManager {
   @Nullable
   public BakedModel getModel(BlockState state, BlockPos pos, BakedModel originalModel, BlockAndTintGetter level) {
      return !state.hasBlockEntity() ? null : this.getModel(state, originalModel, level.getBlockEntity(pos));
   }

   @Nullable
   public BakedModel getModel(BlockState state, BakedModel originalModel, BlockEntity be) {
      if (be == null) {
         return null;
      } else {
         BlockEntityExt ext = (BlockEntityExt)be;
         if (ext.embbe$isSupported() && ext.embbe$hasSpecialRenderer() && ext.embbe$isEnabled()) {
            if (ext.embbe$renderModeDelayed() == RenderModeManager.RenderMode.TERRAIN) {
               String group = Registry.getGroup(state);
               SpecialModelBuilderGetter.SpecialModelBuilder specialModelBuilder = SpecialModelBuilderGetter.getSpecialModelProvider(state, group);
               if (specialModelBuilder != null) {
                  Object cacheKey = specialModelBuilder.getCacheKey(be);
                  BakedModel cached = ResourceUtil.getModel(state, cacheKey);
                  if (cached != null) {
                     return cached;
                  }

                  BakedModel model = specialModelBuilder.build(state, be, ResourceUtil.getDefaultModel(state));
                  ResourceUtil.cache(state, cacheKey, model);
                  return model;
               }

               SpecialModelGetter.SpecialModelProvider specialModelProvider = SpecialModelGetter.getSpecialModelProvider(state, group);
               if (specialModelProvider != null) {
                  Object cacheKey = specialModelProvider.getCacheKeyProvider().apply(be);
                  BakedModel cached = ResourceUtil.getModel(state, cacheKey);
                  if (cached != null) {
                     return cached;
                  }

                  PoseStack poseStack = new PoseStack();
                  ModelLayerLocation layerLocation = specialModelProvider.getModelLayerLocationProvider().apply(state, be);
                  if (layerLocation == null) {
                     return this.fail(be);
                  }

                  TransformationGetter.applyTransformation(state, poseStack, group);
                  ResourceLocation material = specialModelProvider.getMaterialProvider().apply(state, be);
                  if (material == null) {
                     return this.fail(be);
                  }

                  BakedModel model = new BlockEntityStateModel(layerLocation, material, poseStack, getAmbientOcclusion(group), state, originalModel.getParticleIcon());
                  if (specialModelProvider.shouldKeepOriginalModel()) {
                     model = new CompositeBlockStateModel(model, ResourceUtil.getDefaultModel(state));
                  }

                  ResourceUtil.cache(state, cacheKey, model);
                  return model;
               }
            }

            return originalModel;
         } else {
            return null;
         }
      }
   }

   public BakedModel getBlockModel(BlockState state, BakedModel originalModel, String group) {
      BakedModel model = ResourceUtil.getModel(state);
      if (model != null) {
         return model;
      } else {
         BakedModel builtModel = ModelGetter.getModel(state, originalModel, group);
         if (builtModel != null) {
            ResourceUtil.cache(state, builtModel);
            return builtModel;
         } else {
            PoseStack poseStack = new PoseStack();
            ModelLayerLocation layerLocation = ModelLayerLocationGetter.getModelLayerLocation(state, group);
            if (layerLocation == null) {
               return null;
            } else {
               ResourceLocation material = MaterialGetter.getMaterial(state, group);
               if (material == null) {
                  return null;
               } else {
                  TransformationGetter.applyTransformation(state, poseStack, group);
                  model = new BlockEntityStateModel(layerLocation, material, poseStack, getAmbientOcclusion(group), state, originalModel.getParticleIcon());
                  if (state.getRenderShape() == RenderShape.MODEL) {
                     model = new CompositeBlockStateModel(model, originalModel);
                  }

                  ResourceUtil.cache(state, model);
                  return model;
               }
            }
         }
      }
   }

   public static boolean getAmbientOcclusion(String group) {
      if (group == null) {
         return false;
      } else {
         return switch (group) {
            case "chest" -> SettingsManager.CHEST_AMBIENT_OCCLUSION.getValue();
            case "banner" -> SettingsManager.BANNER_AMBIENT_OCCLUSION.getValue();
            case "skull" -> SettingsManager.SKULL_AMBIENT_OCCLUSION.getValue();
            case "bell" -> SettingsManager.BELL_AMBIENT_OCCLUSION.getValue();
            case "decorated_pot" -> SettingsManager.DECORATED_POT_AMBIENT_OCCLUSION.getValue();
            case "copper_golem_statue" -> SettingsManager.COPPER_GOLEM_AMBIENT_OCCLUSION.getValue();
            case "shulker_box" -> SettingsManager.SHULKER_BOX_AMBIENT_OCCLUSION.getValue();
            case "sign" -> SettingsManager.SIGN_AMBIENT_OCCLUSION.getValue();
            case "hanging_sign" -> SettingsManager.SIGN_AMBIENT_OCCLUSION.getValue();
            case "bed" -> SettingsManager.BED_AMBIENT_OCCLUSION.getValue();
            default -> false;
         };
      }
   }

   @Nullable
   public BakedModel fail(BlockEntity be) {
      ((BlockEntityExt)be).embbe$hasSpecialRenderer(false);
      ((BlockEntityExt)be).embbe$renderModeDelayed(RenderModeManager.RenderMode.ENTITY);
      return null;
   }
}
