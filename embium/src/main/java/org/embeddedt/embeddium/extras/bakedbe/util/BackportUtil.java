package org.embeddedt.embeddium.extras.bakedbe.util;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class BackportUtil {
   public static <T extends Comparable<T>> T getValueOrElse(BlockState state, Property<T> property, T fallback) {
      return (T)(state.hasProperty(property) ? state.getValue(property) : fallback);
   }
}
