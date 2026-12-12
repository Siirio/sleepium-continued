package dev.lull.merged.compat.mixin.immersiveweathering;

import com.ordana.immersive_weathering.data.block_growths.BlockPair;
import com.ordana.immersive_weathering.data.block_growths.growths.ConfigurableBlockGrowth;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(
   value = {ConfigurableBlockGrowth.class},
   remap = false
)
public interface ConfigurableBlockGrowthAccessor {
   @Accessor("maxRange")
   int sleepc$getMaxRange();

   @Accessor("growthForDirection")
   SimpleWeightedRandomList<Direction> sleepc$getGrowthForDirection();

   @Accessor("blockGrowths")
   Map<Direction, SimpleWeightedRandomList<BlockPair>> sleepc$getBlockGrowths();

   @Invoker("getStateToPlace")
   BlockState sleepc$getStateToPlace(BlockState var1, BlockState var2, Level var3, BlockPos var4);
}
