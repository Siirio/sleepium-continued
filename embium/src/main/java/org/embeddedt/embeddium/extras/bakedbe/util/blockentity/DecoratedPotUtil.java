package org.embeddedt.embeddium.extras.bakedbe.util.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.embeddedt.embeddium.extras.bakedbe.model.BlockEntityStateModel;
import org.embeddedt.embeddium.extras.bakedbe.model.CompositeBlockStateModel;
import org.embeddedt.embeddium.extras.bakedbe.registry.MaterialGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelLayerLocationGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelBuilderGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.TransformationGetter;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.BlockEntityModelsManager;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotPatterns;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity.Decorations;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

public class DecoratedPotUtil {
   public static ResourceLocation getMaterial(BlockState state) {
      return Sheets.getDecoratedPotMaterial(DecoratedPotPatterns.BASE).texture();
   }

   public static ModelLayerLocation getModelLayerLocation(BlockState state) {
      return ModelLayers.DECORATED_POT_BASE;
   }

   public static ModelLayerLocation getSideModelLayerLocation(BlockState state) {
      return ModelLayers.DECORATED_POT_SIDES;
   }

   public static void transform(BlockState state, PoseStack poseStack) {
      Direction facing = (Direction)state.getValue(BlockStateProperties.HORIZONTAL_FACING);
      poseStack.pushPose();
      poseStack.translate(0.5, 0.0, 0.5);
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
      poseStack.translate(-0.5, 0.0, -0.5);
   }

   public static BakedModel getModel(BlockState state, BakedModel originalModel) {
      return getModel(state, originalModel, null);
   }

   public static BakedModel getModel(BlockState state, BakedModel originalModel, @Nullable BlockEntity blockEntity) {
      String group = "decorated_pot";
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
            boolean ao = BlockEntityModelsManager.getAmbientOcclusion(group);
            TextureAtlasSprite particleMaterial = originalModel.getParticleIcon();
            BakedModel model = new BlockEntityStateModel(layerLocation, material, poseStack, ao, state, particleMaterial);
            layerLocation = getSideModelLayerLocation(state);
            Decorations decorations = blockEntity instanceof DecoratedPotBlockEntity decoratedPotBlockEntity
               ? decoratedPotBlockEntity.getDecorations()
               : Decorations.EMPTY;
            model = appendRotatedSideModel(model, state, poseStack, ao, particleMaterial, layerLocation, decorations.front(), 0.0F);
            model = appendRotatedSideModel(model, state, poseStack, ao, particleMaterial, layerLocation, decorations.right(), (float) (Math.PI / 2));
            model = appendRotatedSideModel(model, state, poseStack, ao, particleMaterial, layerLocation, decorations.back(), (float) Math.PI);
            model = appendRotatedSideModel(model, state, poseStack, ao, particleMaterial, layerLocation, decorations.left(), (float) (-Math.PI / 2));
            if (state.getRenderShape() == RenderShape.MODEL) {
               model = new CompositeBlockStateModel(model, originalModel);
            }

            return model;
         }
      }
   }

   private static BakedModel appendRotatedSideModel(
      BakedModel model,
      BlockState state,
      PoseStack poseStack,
      boolean ao,
      TextureAtlasSprite particleMaterial,
      ModelLayerLocation frontSideLayer,
      Item sherdItem,
      float rot
   ) {
      poseStack.pushPose();
      if (rot != 0.0F) {
         poseStack.rotateAround(Axis.YP.rotation(rot), 0.5F, 0.5F, 0.5F);
      }

      BakedModel sideModel = new BlockEntityStateModel(frontSideLayer, resolveSideTexture(sherdItem), poseStack, ao, state, particleMaterial);
      poseStack.popPose();
      return new CompositeBlockStateModel(model, sideModel);
   }

   private static ResourceLocation resolveSideTexture(Item item) {
      Material material = Sheets.getDecoratedPotMaterial(DecoratedPotPatterns.getResourceKey(item));
      if (material == null) {
         material = Sheets.getDecoratedPotMaterial(DecoratedPotPatterns.getResourceKey(Items.BRICK));
      }

      return material.texture();
   }

   private static Decorations getCacheKey(BlockEntity be) {
      return be instanceof DecoratedPotBlockEntity decoratedPotBlockEntity ? decoratedPotBlockEntity.getDecorations() : Decorations.EMPTY;
   }

   public static class PotWithDecorationsBuilder implements SpecialModelBuilderGetter.SpecialModelBuilder {
      @Nullable
      @Override
      public BakedModel build(BlockState state, BlockEntity be, BakedModel originalModel) {
         return DecoratedPotUtil.getModel(state, originalModel, be);
      }

      @Override
      public Object getCacheKey(BlockEntity be) {
         return DecoratedPotUtil.getCacheKey(be);
      }
   }
}
