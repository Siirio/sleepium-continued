package org.embeddedt.embeddium.extras.bakedbe.registry;

import com.mojang.blaze3d.vertex.PoseStack;
import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.BannerUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.BedUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.BellUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.ChestUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.DecoratedPotUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.HangingSignUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.ShulkerBoxUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.SignUtil;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.SkullBlockUtil;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TransformationGetter {
   private static final Map<BlockEntityType<?>, BiConsumer<BlockState, PoseStack>> transformationProviders = new ConcurrentHashMap<>();
   private static final Map<Block, BiConsumer<BlockState, PoseStack>> perBlockTransformationProviders = new ConcurrentHashMap<>();
   private static final Map<String, BiConsumer<BlockState, PoseStack>> defaultTransformationProviders = new ConcurrentHashMap<>();

   public static void init() {
      registerDefault("chest", ChestUtil::transform);
      registerDefault("skull", SkullBlockUtil::transform);
      registerDefault("bell", BellUtil::transform);
      registerDefault("banner", BannerUtil::transform);
      registerDefault("shulker_box", ShulkerBoxUtil::transform);
      registerDefault("decorated_pot", DecoratedPotUtil::transform);
      registerDefault("sign", SignUtil::transform);
      registerDefault("hanging_sign", HangingSignUtil::transform);
      registerDefault("bed", BedUtil::transform);
   }

   public static void registerDefault(String group, BiConsumer<BlockState, PoseStack> getter) {
      if (!Registry.hasGroup(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a default transformation getter in a non existing group: {}", group);
      } else {
         defaultTransformationProviders.put(group, getter);
      }
   }

   public static void register(BlockEntityType<?> beType, BiConsumer<BlockState, PoseStack> getter) {
      transformationProviders.put(beType, getter);
   }

   public static void register(Block block, BiConsumer<BlockState, PoseStack> getter) {
      perBlockTransformationProviders.put(block, getter);
   }

   public static void applyTransformation(BlockState state, PoseStack poseStack) {
      applyTransformation(state, poseStack, null);
   }

   public static void applyTransformation(BlockState state, PoseStack poseStack, String group) {
      if (state.hasBlockEntity()) {
         Block block = state.getBlock();
         BiConsumer<BlockState, PoseStack> provider = perBlockTransformationProviders.get(block);
         if (provider != null) {
            provider.accept(state, poseStack);
         } else {
            BlockEntityType<?> beType = Registry.getBlockEntityType(state);
            if (beType != null) {
               provider = transformationProviders.get(beType);
               if (provider != null) {
                  provider.accept(state, poseStack);
               } else {
                  if (group == null) {
                     group = Registry.getGroup(beType);
                  }

                  if (group != null) {
                     provider = defaultTransformationProviders.get(group);
                  }

                  if (provider != null) {
                     provider.accept(state, poseStack);
                  }
               }
            }
         }
      }
   }
}
