package org.embeddedt.embeddium.extras.bakedbe.api.registry;

import com.mojang.blaze3d.vertex.PoseStack;
import org.embeddedt.embeddium.extras.bakedbe.registry.MaterialGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelLayerLocationGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelBuilderGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.TransformationGetter;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.util.TriConsumer;

public class RegistryApi {
   public static void registerGroup(String id) {
      Registry.registerGroup(id);
   }

   @Deprecated
   public static void registerBlockEntityType(BlockEntityType<?> type, String id) {
      Registry.addBlockEntityTypeInGroup(id, type);
   }

   public static void registerBlockEntityType(String id, BlockEntityType<?>... types) {
      Registry.addBlockEntityTypeInGroup(id, types);
   }

   public static void registerMaterialProvider(String id, Function<BlockState, ResourceLocation> provider) {
      MaterialGetter.registerDefault(id, provider);
   }

   public static void registerMaterialProvider(BlockEntityType<?> type, Function<BlockState, ResourceLocation> provider) {
      MaterialGetter.register(type, provider);
   }

   public static void registerMaterialProvider(Block block, Function<BlockState, ResourceLocation> provider) {
      MaterialGetter.register(block, provider);
   }

   public static <T extends BlockEntity> void registerSupportedBlockEntity(T be) {
      ((BlockEntityExt)be).embbe$isSupported(true);
   }

   public static void registerTransformationProvider(String id, BiConsumer<BlockState, PoseStack> provider) {
      TransformationGetter.registerDefault(id, provider);
   }

   public static void registerTransformationProvider(BlockEntityType<?> type, BiConsumer<BlockState, PoseStack> provider) {
      TransformationGetter.register(type, provider);
   }

   public static void registerTransformationProvider(Block block, BiConsumer<BlockState, PoseStack> provider) {
      TransformationGetter.register(block, provider);
   }

   public static void registerModelLayerLocationProvider(String id, Function<BlockState, ModelLayerLocation> provider) {
      ModelLayerLocationGetter.registerDefault(id, provider);
   }

   public static void registerModelLayerLocationProvider(BlockEntityType<?> type, Function<BlockState, ModelLayerLocation> provider) {
      ModelLayerLocationGetter.register(type, provider);
   }

   public static void registerModelLayerLocationProvider(Block block, Function<BlockState, ModelLayerLocation> provider) {
      ModelLayerLocationGetter.register(block, provider);
   }

   public static void registerSpecialModelProvider(
      BlockEntityType<?> type,
      BiFunction<BlockState, BlockEntity, ModelLayerLocation> modelLayerLocationProvider,
      BiFunction<BlockState, BlockEntity, ResourceLocation> materialProvider,
      TriConsumer<BlockState, BlockEntity, PoseStack> transformationProvider,
      Function<BlockEntity, Object> cacheKeyProvider
   ) {
      SpecialModelGetter.register(
         type, new SpecialModelGetter.SpecialModelProvider(modelLayerLocationProvider, materialProvider, transformationProvider, cacheKeyProvider)
      );
   }

   public static void registerSpecialModelProvider(
      String id,
      BiFunction<BlockState, BlockEntity, ModelLayerLocation> modelLayerLocationProvider,
      BiFunction<BlockState, BlockEntity, ResourceLocation> materialProvider,
      TriConsumer<BlockState, BlockEntity, PoseStack> transformationProvider,
      Function<BlockEntity, Object> cacheKeyProvider
   ) {
      SpecialModelGetter.registerDefault(
         id, new SpecialModelGetter.SpecialModelProvider(modelLayerLocationProvider, materialProvider, transformationProvider, cacheKeyProvider)
      );
   }

   public static void registerSpecialModelProvider(
      Block block,
      BiFunction<BlockState, BlockEntity, ModelLayerLocation> modelLayerLocationProvider,
      BiFunction<BlockState, BlockEntity, ResourceLocation> materialProvider,
      TriConsumer<BlockState, BlockEntity, PoseStack> transformationProvider,
      Function<BlockEntity, Object> cacheKeyProvider
   ) {
      SpecialModelGetter.register(
         block, new SpecialModelGetter.SpecialModelProvider(modelLayerLocationProvider, materialProvider, transformationProvider, cacheKeyProvider)
      );
   }

   public static void registerModelBuilder(String id, ModelGetter.ModelBuilder builder) {
      ModelGetter.registerDefault(id, builder);
   }

   public static void registerModelBuilder(BlockEntityType<?> type, ModelGetter.ModelBuilder builder) {
      ModelGetter.register(type, builder);
   }

   public static void registerModelBuilder(Block block, ModelGetter.ModelBuilder builder) {
      ModelGetter.register(block, builder);
   }

   public static void registerSpecialModelBuilder(String id, SpecialModelBuilderGetter.SpecialModelBuilder builder) {
      SpecialModelBuilderGetter.registerDefault(id, builder);
   }

   public static void registerSpecialModelBuilder(BlockEntityType<?> type, SpecialModelBuilderGetter.SpecialModelBuilder builder) {
      SpecialModelBuilderGetter.register(type, builder);
   }

   public static void registerSpecialModelBuilder(Block block, SpecialModelBuilderGetter.SpecialModelBuilder builder) {
      SpecialModelBuilderGetter.register(block, builder);
   }

   public static void runWhenReady(Runnable runnable) {
      Registry.runWhenReady(runnable);
   }
}
