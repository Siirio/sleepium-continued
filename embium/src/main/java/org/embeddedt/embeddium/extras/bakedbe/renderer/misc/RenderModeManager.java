package org.embeddedt.embeddium.extras.bakedbe.renderer.misc;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.api.rendering.MeshingPredicatesAPI;
import org.embeddedt.embeddium.extras.bakedbe.chunk.ChunkTaskHolder;
import org.embeddedt.embeddium.extras.bakedbe.config.Option;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.registry.MaterialGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.ModelLayerLocationGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelBuilderGetter;
import org.embeddedt.embeddium.extras.bakedbe.registry.SpecialModelGetter;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RenderModeManager {
   public static void setRenderMode(BlockEntity be, RenderModeManager.RenderMode mode, BlockPos pos) {
      setRenderMode((BlockEntityExt)be, mode, pos);
   }

   public static void setRenderMode(BlockEntityExt ext, RenderModeManager.RenderMode mode, BlockPos pos) {
      if (ext.embbe$renderMode() != mode) {
         setDirty(pos);
         ext.embbe$renderMode(mode);
         ext.embbe$renderModeDelayed(mode);
      }
   }

   public static <T extends BlockEntity> boolean shouldRenderEntity(BlockEntityExt ext) {
      return !isBaked(ext) || ext.embbe$renderBoth();
   }

   public static <T extends BlockEntity> boolean isBaked(T be) {
      return isBaked((BlockEntityExt)be);
   }

   public static <T extends BlockEntity> boolean isBaked(BlockEntityExt ext) {
      return ext.embbe$isEnabled() && ext.embbe$renderMode() == RenderModeManager.RenderMode.TERRAIN && !ext.embbe$forceEntity() && ext.embbe$isSupported();
   }

   public static <T extends BlockEntity> void setRenderModeDelayed(T be, RenderModeManager.RenderMode mode, BlockPos pos) {
      setRenderModeDelayed((BlockEntityExt)be, mode, pos);
   }

   public static void setRenderModeDelayed(BlockEntityExt ext, RenderModeManager.RenderMode mode, BlockPos pos) {
      if (ext.embbe$renderModeDelayed() != mode && (mode != RenderModeManager.RenderMode.TERRAIN || canBeTerrain(ext))) {
         ext.embbe$renderModeDelayed(mode);
         setDirty(pos);
      }
   }

   public static void setDirty(BlockPos pos) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null) {
         if (!client.isSameThread()) {
            client.execute(() -> setDirty(pos));
         } else {
            BlockState state = client.level.getBlockState(pos);
            client.levelRenderer.blockChanged(Minecraft.getInstance().level, pos, state, state, 8);
         }
      }
   }

   public static void updateBlockEntityOnChunkRemesh(BlockEntityExt ext, SectionPos pos) {
      if (ext.embbe$isSupported()) {
         if (!SettingsManager.MOD_TOGGLE.getValue()) {
            ext.embbe$isEnabled(false);
         } else {
            String group = Registry.getGroup(((BlockEntity)ext).getType());
            if (group == null) {
               return;
            }

            Option<Boolean> option = SettingsManager.GROUP_TOGGLE_SETTINGS.get(group);
            boolean isConfigEnabled = true;
            if (option != null) {
               isConfigEnabled = option.getValue();
            }

            ext.embbe$isEnabled(isConfigEnabled && MeshingPredicatesAPI.shouldMesh((BlockEntity)ext));
            if (ext.embbe$isEnabled()) {
               if (ext.embbe$isTimerFinished()) {
                  ChunkTaskHolder.addTask(pos, () -> ext.embbe$renderMode(RenderModeManager.RenderMode.TERRAIN));
               }

               if (ext.embbe$renderMode() != ext.embbe$renderModeDelayed()) {
                  ChunkTaskHolder.addTask(pos, () -> ext.embbe$renderMode(ext.embbe$renderModeDelayed()));
               }
            }
         }
      }
   }

   public static boolean canBeTerrain(BlockEntityExt ext) {
      if (Minecraft.getInstance().level == null) {
         return false;
      } else {
         BlockEntity be = (BlockEntity)ext;
         BlockState state = be.getBlockState();
         String group = Registry.getGroup(state);

         try {
            SpecialModelGetter.SpecialModelProvider customModelProvider = SpecialModelGetter.getSpecialModelProvider(state, group);
            SpecialModelBuilderGetter.SpecialModelBuilder specialModelBuilder = SpecialModelBuilderGetter.getSpecialModelProvider(state, group);
            if (ext.embbe$hasSpecialRenderer() && (customModelProvider != null || specialModelBuilder != null)) {
               if (specialModelBuilder == null && customModelProvider != null) {
                  if (customModelProvider.getModelLayerLocationProvider().apply(state, be) == null) {
                     return false;
                  }

                  if (customModelProvider.getMaterialProvider().apply(state, be) == null) {
                     return false;
                  }
               }
            } else {
               if (ModelGetter.getModel(state, BakedBlockEntities.EMPTY_BAKED_MODEL) != null) {
                  return true;
               }

               if (ModelLayerLocationGetter.getModelLayerLocation(state, group) == null) {
                  return false;
               }

               if (MaterialGetter.getMaterial(state, group) == null) {
                  return false;
               }
            }

            return true;
         } catch (Exception var6) {
            BakedBlockEntities.LOGGER.warn("Exception while checking if block entity can be rendered as terrain: ", var6);
            return false;
         }
      }
   }

   public static enum RenderMode {
      TERRAIN,
      ENTITY;
   }
}
