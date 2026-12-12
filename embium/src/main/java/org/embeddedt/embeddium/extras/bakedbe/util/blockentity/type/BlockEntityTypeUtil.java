package org.embeddedt.embeddium.extras.bakedbe.util.blockentity.type;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.Nullable;

public class BlockEntityTypeUtil {
   @Nullable
   public static BlockEntityType<?> getBlockEntityType(String namespace, String path) {
      return getBlockEntityType(ResourceLocation.tryBuild(namespace, path));
   }

   @Nullable
   public static BlockEntityType<?> getBlockEntityType(ResourceLocation id) {
      return (BlockEntityType<?>)BuiltInRegistries.BLOCK_ENTITY_TYPE.get(id);
   }
}
