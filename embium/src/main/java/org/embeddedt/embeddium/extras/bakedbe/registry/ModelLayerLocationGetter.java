package org.embeddedt.embeddium.extras.bakedbe.registry;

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
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ModelLayerLocationGetter {
   private static final Map<BlockEntityType<?>, Function<BlockState, ModelLayerLocation>> modelLayerLocationProviders = new ConcurrentHashMap<>();
   private static final Map<Block, Function<BlockState, ModelLayerLocation>> perBlockModelLayerLocationProviders = new ConcurrentHashMap<>();
   private static final Map<String, Function<BlockState, ModelLayerLocation>> defaultModelLayerLocationProviders = new ConcurrentHashMap<>();

   public static void init() {
      registerDefault("chest", ChestUtil::getModelLayerLocation);
      registerDefault("skull", SkullBlockUtil::getModelLayerLocation);
      registerDefault("bell", BellUtil::getModelLayerLocation);
      registerDefault("banner", BannerUtil::getModelLayerLocation);
      registerDefault("shulker_box", ShulkerBoxUtil::getModelLayerLocation);
      registerDefault("decorated_pot", DecoratedPotUtil::getModelLayerLocation);
      registerDefault("sign", SignUtil::getModelLayerLocation);
      registerDefault("hanging_sign", HangingSignUtil::getModelLayerLocation);
      registerDefault("bed", BedUtil::getModelLayerLocation);
   }

   public static void registerDefault(String group, Function<BlockState, ModelLayerLocation> getter) {
      if (!Registry.hasGroup(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a default modelLayerLocation getter in a non existing group: {}", group);
      } else {
         defaultModelLayerLocationProviders.put(group, getter);
      }
   }

   public static void register(BlockEntityType<?> beType, Function<BlockState, ModelLayerLocation> getter) {
      modelLayerLocationProviders.put(beType, getter);
   }

   public static void register(Block block, Function<BlockState, ModelLayerLocation> getter) {
      perBlockModelLayerLocationProviders.put(block, getter);
   }

   public static ModelLayerLocation getModelLayerLocation(BlockState state) {
      return getModelLayerLocation(state, null);
   }

   public static ModelLayerLocation getModelLayerLocation(BlockState state, String group) {
      if (!state.hasBlockEntity()) {
         return null;
      } else {
         Block block = state.getBlock();
         Function<BlockState, ModelLayerLocation> provider = perBlockModelLayerLocationProviders.get(block);
         if (provider != null) {
            return provider.apply(state);
         } else {
            BlockEntityType<?> beType = Registry.getBlockEntityType(state);
            if (beType == null) {
               return null;
            } else {
               provider = modelLayerLocationProviders.get(beType);
               if (provider != null) {
                  return provider.apply(state);
               } else {
                  if (group == null) {
                     group = Registry.getGroup(beType);
                  }

                  if (group != null) {
                     provider = defaultModelLayerLocationProviders.get(group);
                  }

                  return provider != null ? provider.apply(state) : null;
               }
            }
         }
      }
   }
}
