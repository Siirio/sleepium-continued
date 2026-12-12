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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class MaterialGetter {
   private static final Map<BlockEntityType<?>, Function<BlockState, ResourceLocation>> materialProviders = new ConcurrentHashMap<>();
   private static final Map<Block, Function<BlockState, ResourceLocation>> perBlockMaterialProviders = new ConcurrentHashMap<>();
   private static final Map<String, Function<BlockState, ResourceLocation>> defaultMaterialProviders = new ConcurrentHashMap<>();

   public static void init() {
      registerDefault("chest", ChestUtil::getMaterial);
      registerDefault("skull", SkullBlockUtil::getMaterial);
      registerDefault("bell", BellUtil::getMaterial);
      registerDefault("banner", BannerUtil::getMaterial);
      registerDefault("shulker_box", ShulkerBoxUtil::getMaterial);
      registerDefault("decorated_pot", DecoratedPotUtil::getMaterial);
      registerDefault("sign", SignUtil::getMaterial);
      registerDefault("hanging_sign", HangingSignUtil::getMaterial);
      registerDefault("bed", BedUtil::getMaterial);
   }

   public static void registerDefault(String group, Function<BlockState, ResourceLocation> getter) {
      if (!Registry.hasGroup(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a default material getter in a non existing group: {}", group);
      } else {
         defaultMaterialProviders.put(group, getter);
      }
   }

   public static void register(BlockEntityType<?> beType, Function<BlockState, ResourceLocation> getter) {
      materialProviders.put(beType, getter);
   }

   public static void register(Block block, Function<BlockState, ResourceLocation> getter) {
      perBlockMaterialProviders.put(block, getter);
   }

   public static ResourceLocation getMaterial(BlockState state) {
      return getMaterial(state, null);
   }

   public static ResourceLocation getMaterial(BlockState state, String group) {
      if (!state.hasBlockEntity()) {
         return null;
      } else {
         Block block = state.getBlock();
         Function<BlockState, ResourceLocation> provider = perBlockMaterialProviders.get(block);
         if (provider != null) {
            return provider.apply(state);
         } else {
            BlockEntityType<?> beType = Registry.getBlockEntityType(state);
            if (beType == null) {
               return null;
            } else {
               provider = materialProviders.get(beType);
               if (provider != null) {
                  return provider.apply(state);
               } else {
                  if (group == null) {
                     group = Registry.getGroup(beType);
                  }

                  if (group != null) {
                     provider = defaultMaterialProviders.get(group);
                  }

                  return provider != null ? provider.apply(state) : null;
               }
            }
         }
      }
   }
}
