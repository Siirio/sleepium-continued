package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.biomespy.ClimateFilter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * /locate structure, eyes and maps: a chunk whose climate none of the structure's biomes is listed in is not tried. Five
 * points of the chunk are looked at; a chunk the game already knows is asked as always.
 */
@Mixin(ChunkGenerator.class)
public abstract class BiomeSearchStructureMixin {
    @WrapOperation(method = "getStructureGeneratingAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/StructureManager;checkStructurePresence(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/levelgen/structure/Structure;Z)Lnet/minecraft/world/level/levelgen/structure/StructureCheckResult;"))
    private static StructureCheckResult sleep$onlyWhereItCanBe(StructureManager manager, ChunkPos chunk, Structure structure,
            boolean skipKnown, Operation<StructureCheckResult> original, @Local(argsOnly = true) LevelReader level) {
        BiomeSearchCheckAccessor check = (BiomeSearchCheckAccessor) ((BiomeSearchManagerAccessor) manager).sleep$structureCheck();
        if (check.sleep$biomeSource() instanceof MultiNoiseBiomeSource source && !check.sleep$loadedChunks().containsKey(chunk.toLong())) {
            ClimateFilter filter = ClimateFilter.of(((BiomeSearchSourceAccessor) source).sleep$parameters(), structure,
                    () -> structure.biomes().stream().toList(), level);
            Climate.Sampler sampler = check.sleep$randomState().sampler();
            int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
            if (filter.filters() && !filter.fits(sampler, x + 8, z + 8) && !filter.fits(sampler, x, z)
                    && !filter.fits(sampler, x + 15, z) && !filter.fits(sampler, x, z + 15) && !filter.fits(sampler, x + 15, z + 15)) {
                return StructureCheckResult.START_NOT_PRESENT;
            }
        }
        return original.call(manager, chunk, structure, skipKnown);
    }
}
