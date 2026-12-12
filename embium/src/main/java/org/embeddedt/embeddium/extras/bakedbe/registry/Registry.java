package org.embeddedt.embeddium.extras.bakedbe.registry;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.api.registry.RegistryApi;
import org.embeddedt.embeddium.extras.bakedbe.compat.blacklist.Blacklist;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.type.BlockEntityTypeUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class Registry {
   private static boolean isInit = false;
   private static final Map<String, Set<BlockEntityType<?>>> supportedBeTypes = new ConcurrentHashMap<>();
   private static final Map<Block, Optional<BlockEntityType<?>>> beTypeCache = new ConcurrentHashMap<>();
   private static final Map<Block, String> blockGroupCache = new ConcurrentHashMap<>();
   private static final Map<BlockEntityType<?>, String> beTypeGroupCache = new ConcurrentHashMap<>();
   private static final List<Runnable> onInitList = new ArrayList<>();
   private static final String noneGroupKey = "OBE_NONE";

   public static void init() {
      if (!isInit) {
         isInit = true;
         register("chest", BlockEntityType.CHEST, BlockEntityType.ENDER_CHEST, BlockEntityType.TRAPPED_CHEST);
         register("bell", BlockEntityType.BELL);
         register("skull", BlockEntityType.SKULL);
         register("banner", BlockEntityType.BANNER);
         register("shulker_box", BlockEntityType.SHULKER_BOX);
         register("decorated_pot", BlockEntityType.DECORATED_POT);
         register("sign", BlockEntityType.SIGN);
         register("hanging_sign", BlockEntityType.HANGING_SIGN);
         register("bed", BlockEntityType.BED);
         MaterialGetter.init();
         TransformationGetter.init();
         ModelLayerLocationGetter.init();
         SpecialModelGetter.init();
         ModelGetter.init();
         SpecialModelBuilderGetter.init();

         for (Runnable onInit : onInitList) {
            onInit.run();
         }
      }
   }

   public static void runWhenReady(Runnable runnable) {
      if (isInit) {
         runnable.run();
      } else {
         onInitList.add(runnable);
      }
   }

   private static void register(String group, BlockEntityType<?>... types) {
      for (BlockEntityType<?> type : types) {
         if (type != null) {
            supportedBeTypes.computeIfAbsent(group, k -> new HashSet<>()).add(type);
            beTypeGroupCache.put(type, group);
         }
      }
   }

   public static void registerGroup(String group) {
      if (!isInit) {
         init();
      }

      if (supportedBeTypes.containsKey(group)) {
         BakedBlockEntities.LOGGER
            .warn(
               "An external mod tried to register an already-existing group ({}), this may cause issues and is probably due to to an incompatibility between 2 mods",
               group
            );
      } else {
         supportedBeTypes.put(group, new HashSet<>());
      }
   }

   public static void addBlockEntityTypeInGroup(String group, BlockEntityType<?>... types) {
      if (!isInit) {
         init();
      }

      if (!supportedBeTypes.containsKey(group)) {
         BakedBlockEntities.LOGGER.error("An external mod tried registering a block entity type in a non existing group: {}", group);
      } else {
         for (BlockEntityType<?> type : types) {
            if (type != null) {
               supportedBeTypes.get(group).add(type);
               beTypeGroupCache.put(type, group);
            }
         }
      }
   }

   public static boolean isSupported(String group, BlockEntity be) {
      if (!isInit) {
         init();
      }

      if (Blacklist.isBlacklisted(be.getBlockState(), group)) {
         return false;
      } else {
         BlockEntityRenderDispatcher beRenderDispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
         if (beRenderDispatcher != null && beRenderDispatcher.getRenderer(be) == null) {
            return false;
         } else if (!supportedBeTypes.containsKey(group)) {
            BakedBlockEntities.LOGGER.warn("An external mod tried accessing a non existing group: {}", group);
            return false;
         } else {
            return supportedBeTypes.get(group).contains(be.getType());
         }
      }
   }

   public static boolean isSupported(String group, BlockState state) {
      if (!state.hasBlockEntity()) {
         return false;
      } else {
         if (!isInit) {
            init();
         }

         if (Blacklist.isBlacklisted(state, group)) {
            return false;
         } else if (!supportedBeTypes.containsKey(group)) {
            BakedBlockEntities.LOGGER.warn("An external mod tried accessing a non existing group: {}", group);
            return false;
         } else {
            return supportedBeTypes.get(group).contains(getBlockEntityType(state));
         }
      }
   }

   public static boolean hasGroup(String group) {
      return supportedBeTypes.containsKey(group);
   }

   public static String getGroup(BlockState state) {
      if (!state.hasBlockEntity()) {
         return null;
      } else {
         Block block = state.getBlock();
         String group = blockGroupCache.get(block);
         if (group == null) {
            group = blockGroupCache.computeIfAbsent(block, key -> {
               BlockEntityType<?> beType = getBlockEntityType(state);
               return getGroupInternal(beType);
            });
         }

         return group.equals("OBE_NONE") ? null : group;
      }
   }

   public static String getGroup(BlockEntityType<?> beType) {
      String group = getGroupInternal(beType);
      return group.equals("OBE_NONE") ? null : group;
   }

   private static String getGroupInternal(BlockEntityType<?> beType) {
      return beType == null ? "OBE_NONE" : beTypeGroupCache.computeIfAbsent(beType, key -> {
         for (Entry<String, Set<BlockEntityType<?>>> entry : supportedBeTypes.entrySet()) {
            if (entry.getValue().contains(key)) {
               return entry.getKey();
            }
         }

         return "OBE_NONE";
      });
   }

   public static BlockEntityType<?> getBlockEntityType(@Nullable BlockState state) {
      if (state != null && state.hasBlockEntity()) {
         Block block = state.getBlock();
         Optional<BlockEntityType<?>> cached = beTypeCache.get(block);
         if (cached != null) {
            return cached.orElse(null);
         } else {
            BlockEntityType<?> match = null;

            for (Set<BlockEntityType<?>> set : supportedBeTypes.values()) {
               for (BlockEntityType<?> type : set) {
                  if (type.isValid(state)) {
                     if (match != null) {
                        BakedBlockEntities.LOGGER
                           .warn(
                              "Inconsistent BlockEntityType match detected for block {} ({}/{}), skipping cache for this query.",
                              new Object[]{block, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(match), BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)}
                           );
                        return null;
                     }

                     match = type;
                  }
               }
            }

            beTypeCache.put(block, Optional.ofNullable(match));
            return match;
         }
      } else {
         return null;
      }
   }

   public static void registerBlock(Block block, BlockEntityType<?> type) {
      beTypeCache.put(block, Optional.ofNullable(type));
   }

   public static void tryRegisterBlockEntityType(String group, String namespace, String path) {
      BlockEntityType<?> type = BlockEntityTypeUtil.getBlockEntityType(namespace, path);
      if (type != null) {
         RegistryApi.registerBlockEntityType(group, type);
      }
   }
}
