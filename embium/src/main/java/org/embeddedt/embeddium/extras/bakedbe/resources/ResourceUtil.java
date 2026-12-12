package org.embeddedt.embeddium.extras.bakedbe.resources;

import com.mojang.blaze3d.vertex.PoseStack;
import org.embeddedt.embeddium.extras.bakedbe.compat.ModCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.emf.EMFCompat;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.model.BlockEntityStateModel;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ResourceUtil {
   private static Map<BlockState, BakedModel> transformedModelCache = new ConcurrentHashMap<>();
   private static Map<ResourceUtil.SpecialModelCacheKey, BakedModel> transformedSpecialModelCache = new ConcurrentHashMap<>();
   private static Map<ResourceUtil.BakedLayerKey, ModelPart> bakedLayersCache = new ConcurrentHashMap<>();
   private static ResourceLocation blockAtlas = ResourceLocation.tryParse("minecraft:textures/atlas/blocks.png");

   public static TextureAtlasSprite getSprite(ResourceLocation id) {
      return (TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(blockAtlas).apply(id);
   }

   public static BakedModel getOrCreateModel(
      ModelLayerLocation modelLayerLocation,
      ResourceLocation texture,
      BlockState blockState,
      PoseStack poseStack,
      boolean useAo,
      TextureAtlasSprite particleMaterial
   ) {
      return transformedModelCache.computeIfAbsent(
         blockState, layer -> new BlockEntityStateModel(modelLayerLocation, texture, poseStack, useAo, blockState, particleMaterial)
      );
   }

   public static BakedModel getOrCreateModel(
      ModelLayerLocation modelLayerLocation,
      ResourceLocation texture,
      BlockState blockState,
      Object cacheKey,
      PoseStack poseStack,
      boolean useAo,
      TextureAtlasSprite particleMaterial
   ) {
      return transformedSpecialModelCache.computeIfAbsent(
         new ResourceUtil.SpecialModelCacheKey(blockState, cacheKey),
         layer -> new BlockEntityStateModel(modelLayerLocation, texture, poseStack, useAo, blockState, particleMaterial)
      );
   }

   public static BakedModel getModel(BlockState state) {
      return transformedModelCache.get(state);
   }

   public static BakedModel getModel(BlockState state, Object cacheKey) {
      return transformedSpecialModelCache.get(new ResourceUtil.SpecialModelCacheKey(state, cacheKey));
   }

   public static boolean cacheContains(BlockState state) {
      return transformedModelCache.containsKey(state);
   }

   public static boolean cacheContains(BlockState state, Object cacheKey) {
      return transformedSpecialModelCache.containsKey(new ResourceUtil.SpecialModelCacheKey(state, cacheKey));
   }

   public static void cache(BlockState blockState, BakedModel model) {
      transformedModelCache.put(blockState, model);
   }

   public static void cache(BlockState blockState, Object cacheKey, BakedModel model) {
      transformedSpecialModelCache.put(new ResourceUtil.SpecialModelCacheKey(blockState, cacheKey), model);
   }

   public static ModelPart bakeLayer(ModelLayerLocation modelLayerLocation, @Nullable BlockState state) {
      BlockEntityType<?> type = null;
      if (ModCompat.isEMFLoaded() && SettingsManager.EMF_COMPAT.getValue()) {
         type = Registry.getBlockEntityType(state);
      }

      ResourceUtil.BakedLayerKey key = new ResourceUtil.BakedLayerKey(modelLayerLocation, type);
      return bakedLayersCache.computeIfAbsent(key, k -> {
         if (k.type != null) {
            EMFCompat.setCurrentSpecifiedModelLoading(k.type);
         }

         ModelPart modelPart = Minecraft.getInstance().getEntityModels().bakeLayer(k.layer);
         if (k.type != null) {
            EMFCompat.resetCurrentSpecifiedModelLoading();
         }

         return modelPart;
      });
   }

   public static void clearCache() {
      transformedSpecialModelCache.clear();
      transformedModelCache.clear();
      bakedLayersCache.clear();
   }

   public static ResourceLocation entityTextureFormatter(ResourceLocation resourceLocation) {
      return ResourceLocation.tryBuild(resourceLocation.getNamespace(), resourceLocation.getPath().replace(".png", "").replace("textures/", ""));
   }

   public static BakedModel getDefaultModel(BlockState blockState) {
      BlockModelShaper modelSet = Minecraft.getInstance().getModelManager().getBlockModelShaper();
      return Registry.getGroup(blockState) != null
         ? modelSet.modelByStateCache.getOrDefault(blockState, modelSet.getModelManager().getMissingModel())
         : modelSet.getBlockModel(blockState);
   }

   public record BakedLayerKey(ModelLayerLocation layer, @Nullable BlockEntityType<?> type) {
   }

   public record SpecialModelCacheKey(BlockState blockState, Object cacheKey) {
   }
}
