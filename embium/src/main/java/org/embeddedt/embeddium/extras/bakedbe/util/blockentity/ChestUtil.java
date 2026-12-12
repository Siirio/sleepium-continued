package org.embeddedt.embeddium.extras.bakedbe.util.blockentity;

import com.ibm.icu.util.Calendar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.embeddedt.embeddium.extras.bakedbe.util.BackportUtil;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;

public class ChestUtil {
   private static final Calendar calendar = Calendar.getInstance();

   public static ResourceLocation getMaterial(BlockState state) {
      Block block = state.getBlock();
      ChestType chestType = BackportUtil.getValueOrElse(state, ChestBlock.TYPE, ChestType.SINGLE);
      if (block instanceof EnderChestBlock) {
         return Sheets.ENDER_CHEST_LOCATION.texture();
      } else if (isXmas()) {
         return chooseMaterial(chestType, Sheets.CHEST_XMAS_LOCATION, Sheets.CHEST_XMAS_LOCATION_LEFT, Sheets.CHEST_XMAS_LOCATION_RIGHT);
      } else {
         return block instanceof TrappedChestBlock
            ? chooseMaterial(chestType, Sheets.CHEST_TRAP_LOCATION, Sheets.CHEST_TRAP_LOCATION_LEFT, Sheets.CHEST_TRAP_LOCATION_RIGHT)
            : chooseMaterial(chestType, Sheets.CHEST_LOCATION, Sheets.CHEST_LOCATION_LEFT, Sheets.CHEST_LOCATION_RIGHT);
      }
   }

   public static ResourceLocation chooseMaterial(ChestType chestType, Material material, Material material2, Material material3) {
      if (chestType == null) {
         return material.texture();
      } else {
         return switch (chestType) {
            case RIGHT -> material3.texture();
            case LEFT -> material2.texture();
            case SINGLE -> material.texture();
            default -> throw new IncompatibleClassChangeError();
         };
      }
   }

   public static ModelLayerLocation getModelLayerLocation(BlockState state) {
      return switch ((ChestType)BackportUtil.getValueOrElse(state, ChestBlock.TYPE, ChestType.SINGLE)) {
         case RIGHT -> ModelLayers.DOUBLE_CHEST_RIGHT;
         case LEFT -> ModelLayers.DOUBLE_CHEST_LEFT;
         case SINGLE -> ModelLayers.CHEST;
         default -> throw new IncompatibleClassChangeError();
      };
   }

   public static ModelLayerLocation getModelLayerLocation(BlockState state, BlockEntity entity) {
      return getModelLayerLocation(state);
   }

   public static void transform(BlockState state, PoseStack poseStack) {
      Direction facing = (Direction)state.getValue(ChestBlock.FACING);
      poseStack.pushPose();
      poseStack.translate(0.5F, 0.5F, 0.5F);
      poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
      poseStack.translate(-0.5F, -0.5F, -0.5F);
   }

   public static void transform(BlockState state, BlockEntity entity, PoseStack poseStack) {
      transform(state, poseStack);
   }

   @Deprecated(
      forRemoval = true
   )
   public static ResourceLocation getChestMaterial(BlockState state) {
      return getMaterial(state);
   }

   @Deprecated(
      forRemoval = true
   )
   public static ModelLayerLocation getChestModelLayerLocation(BlockState state) {
      return getModelLayerLocation(state);
   }

   @Deprecated(
      forRemoval = true
   )
   public static void transformChest(BlockState state, PoseStack poseStack) {
      transform(state, poseStack);
   }

   @Deprecated(
      forRemoval = true
   )
   public static ResourceLocation getChestMaterial(BlockState state, BlockEntity be) {
      return getMaterial(state);
   }

   @Deprecated(
      forRemoval = true
   )
   public static ModelLayerLocation getChestModelLayerLocation(BlockState state, BlockEntity be) {
      return getModelLayerLocation(state, be);
   }

   @Deprecated(
      forRemoval = true
   )
   public static void transformChest(BlockState state, BlockEntity be, PoseStack poseStack) {
      transform(state, be, poseStack);
   }

   @Nullable
   public static ChestBlockEntity getOtherHalf(Level level, BlockPos pos, BlockState state) {
      ChestType type = BackportUtil.getValueOrElse(state, BlockStateProperties.CHEST_TYPE, ChestType.SINGLE);
      if (type == ChestType.SINGLE) {
         return null;
      } else {
         BlockPos connectedPos = pos.relative(ChestBlock.getConnectedDirection(state));
         BlockState connectedState = level.getBlockState(connectedPos);
         return level.getBlockEntity(connectedPos) instanceof ChestBlockEntity neighborChest && connectedState.is(state.getBlock()) ? neighborChest : null;
      }
   }

   public static boolean isXmas() {
      return calendar.get(2) + 1 == 12 && calendar.get(5) >= 24 && calendar.get(5) <= 26;
   }
}
