package org.embeddedt.embeddium.extras.bakedbe.registry;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.DecoratedPotUtil;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class ModelGetter {
   private static final Map<BlockEntityType<?>, ModelGetter.ModelBuilder> modelBuilders = new ConcurrentHashMap<>();
   private static final Map<Block, ModelGetter.ModelBuilder> perBlockModelBuilders = new ConcurrentHashMap<>();
   private static final Map<String, ModelGetter.ModelBuilder> defaultModelBuilders = new ConcurrentHashMap<>();

   public static void init() {
      registerDefault("decorated_pot", DecoratedPotUtil::getModel);
   }

   public static void registerDefault(String group, ModelGetter.ModelBuilder builder) {
      if (!Registry.hasGroup(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a default model builder in a non existing group: {}", group);
      } else {
         defaultModelBuilders.put(group, builder);
      }
   }

   public static void register(BlockEntityType<?> beType, ModelGetter.ModelBuilder builder) {
      modelBuilders.put(beType, builder);
   }

   public static void register(Block block, ModelGetter.ModelBuilder builder) {
      perBlockModelBuilders.put(block, builder);
   }

   public static BakedModel getModel(BlockState state, BakedModel originalModel) {
      return getModel(state, originalModel, null);
   }

   public static BakedModel getModel(BlockState state, BakedModel originalModel, String group) {
      if (!state.hasBlockEntity()) {
         return null;
      } else {
         Block block = state.getBlock();
         ModelGetter.ModelBuilder builder = perBlockModelBuilders.get(block);
         if (builder != null) {
            return builder.build(state, originalModel);
         } else {
            BlockEntityType<?> beType = Registry.getBlockEntityType(state);
            if (beType == null) {
               return null;
            } else {
               builder = modelBuilders.get(beType);
               if (builder != null) {
                  return builder.build(state, originalModel);
               } else {
                  if (group == null) {
                     group = Registry.getGroup(beType);
                  }

                  if (group != null) {
                     builder = defaultModelBuilders.get(group);
                  }

                  return builder != null ? builder.build(state, originalModel) : null;
               }
            }
         }
      }
   }

   @FunctionalInterface
   public interface ModelBuilder {
      @Nullable
      BakedModel build(BlockState var1, BakedModel var2);
   }
}
