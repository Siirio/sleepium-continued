package dev.lull.opt;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StructureCheck.class)
public interface BiomeSearchCheckAccessor {
    @Accessor("biomeSource")
    BiomeSource sleep$biomeSource();

    @Accessor("randomState")
    RandomState sleep$randomState();

    @Accessor("loadedChunks")
    Long2ObjectMap<Object2IntMap<Structure>> sleep$loadedChunks();
}
