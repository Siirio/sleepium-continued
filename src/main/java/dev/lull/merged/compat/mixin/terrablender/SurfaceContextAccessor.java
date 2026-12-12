package dev.lull.merged.compat.mixin.terrablender;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.SurfaceRules.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({Context.class})
public interface SurfaceContextAccessor {
   @Accessor("biome")
   Supplier<Holder<Biome>> sleepc$getBiome();
}
