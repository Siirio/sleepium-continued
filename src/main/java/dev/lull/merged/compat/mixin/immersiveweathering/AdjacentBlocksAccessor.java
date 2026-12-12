package dev.lull.merged.compat.mixin.immersiveweathering;

import com.ordana.immersive_weathering.data.fluid_generators.SelfFluidGenerator.AdjacentBlocks;
import java.util.List;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {AdjacentBlocks.class},
   remap = false
)
public interface AdjacentBlocksAccessor {
   @Accessor("anyBlocks")
   List<RuleTest> sleepc$getAnyBlocks();

   @Accessor("sidesBlocks")
   List<RuleTest> sleepc$getSidesBlocks();

   @Accessor("upBlock")
   RuleTest sleepc$getUpBlock();

   @Accessor("downBlock")
   RuleTest sleepc$getDownBlock();
}
