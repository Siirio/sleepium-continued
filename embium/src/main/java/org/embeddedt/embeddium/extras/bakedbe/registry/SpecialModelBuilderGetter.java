package org.embeddedt.embeddium.extras.bakedbe.registry;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.DecoratedPotUtil;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SpecialModelBuilderGetter {
   private static final Map<BlockEntityType<?>, SpecialModelBuilderGetter.SpecialModelBuilder> specialModelBuilders = new ConcurrentHashMap<>();
   private static final Map<Block, SpecialModelBuilderGetter.SpecialModelBuilder> perBlockSpecialModelBuilders = new ConcurrentHashMap<>();
   private static final Map<String, SpecialModelBuilderGetter.SpecialModelBuilder> defaultSpecialModelBuilders = new ConcurrentHashMap<>();

   public static void init() {
      registerDefault("decorated_pot", new DecoratedPotUtil.PotWithDecorationsBuilder());
   }

   public static void registerDefault(String group, SpecialModelBuilderGetter.SpecialModelBuilder getter) {
      if (!Registry.hasGroup(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a default special model builder in a non existing group: {}", group);
      } else {
         defaultSpecialModelBuilders.put(group, getter);
      }
   }

   public static void register(BlockEntityType<?> beType, SpecialModelBuilderGetter.SpecialModelBuilder getter) {
      specialModelBuilders.put(beType, getter);
   }

   public static void register(Block block, SpecialModelBuilderGetter.SpecialModelBuilder getter) {
      perBlockSpecialModelBuilders.put(block, getter);
   }

   public static SpecialModelBuilderGetter.SpecialModelBuilder getSpecialModelProvider(BlockState state) {
      return getSpecialModelProvider(state, null);
   }

   public static SpecialModelBuilderGetter.SpecialModelBuilder getSpecialModelProvider(BlockState state, String group) {
      if (!state.hasBlockEntity()) {
         return null;
      } else {
         Block block = state.getBlock();
         SpecialModelBuilderGetter.SpecialModelBuilder provider = perBlockSpecialModelBuilders.get(block);
         if (provider != null) {
            return provider;
         } else {
            BlockEntityType<?> beType = Registry.getBlockEntityType(state);
            if (beType == null) {
               return null;
            } else {
               provider = specialModelBuilders.get(beType);
               if (provider != null) {
                  return provider;
               } else {
                  if (group == null) {
                     group = Registry.getGroup(beType);
                  }

                  if (group != null) {
                     provider = defaultSpecialModelBuilders.get(group);
                  }

                  return provider != null ? provider : null;
               }
            }
         }
      }
   }

   public interface SpecialModelBuilder {
      @Nullable
      BakedModel build(BlockState var1, BlockEntity var2, BakedModel var3);

      Object getCacheKey(BlockEntity var1);
   }
}
