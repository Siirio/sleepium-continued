package org.embeddedt.embeddium.extras.bakedbe.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;

public class CompositeBlockStateModel implements BakedModel {
   private final BakedModel[] models;

   public CompositeBlockStateModel(BakedModel... models) {
      this.models = Arrays.stream(models).filter(model -> model != null && model != this).toArray(BakedModel[]::new);
   }

   public TextureAtlasSprite getParticleIcon() {
      for (BakedModel model : this.models) {
         TextureAtlasSprite particleIcon = model.getParticleIcon();
         if (particleIcon != null) {
            return particleIcon;
         }
      }

      return null;
   }

   public List<BakedQuad> getQuads(BlockState arg0, Direction arg1, RandomSource arg2) {
      List<BakedQuad> output = new ArrayList<>();

      for (BakedModel model : this.models) {
         output.addAll(model.getQuads(arg0, arg1, arg2));
      }

      return output;
   }

   public ItemTransforms getTransforms() {
      return this.models[0].getTransforms();
   }

   public boolean isGui3d() {
      return this.models[0].isGui3d();
   }

   public boolean useAmbientOcclusion() {
      return this.models[0].useAmbientOcclusion();
   }

   public boolean usesBlockLight() {
      return this.models[0].usesBlockLight();
   }

   public boolean isCustomRenderer() {
      return this.models[0].isCustomRenderer();
   }

   public ItemOverrides getOverrides() {
      return this.models[0].getOverrides();
   }

   public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
      return ChunkRenderTypeSet.of(new RenderType[]{RenderType.cutoutMipped()});
   }
}
