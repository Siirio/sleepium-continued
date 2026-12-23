package dev.lull.nat.mixin;

import java.util.List;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NoiseChunk.class)
public interface NoiseChunkAccessor {
    @Accessor("sliceFillingContextProvider")
    DensityFunction.ContextProvider sleep$sliceProvider();

    @Accessor("interpolators")
    List<NoiseChunk.NoiseInterpolator> sleep$interpolators();
}
