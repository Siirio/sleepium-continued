package dev.lull.opt;

import com.mojang.datafixers.util.Pair;
import dev.lull.optsupport.RingWalk;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * StructureRingWalk (-Dlab.opt.StructureRingWalkMixin): /locate, maps and eyes search random-spread structures ring by
 * ring, and vanilla walks all (2r + 1)^2 cells of each ring's square to look at the 8r on its edge (1.3 million cells
 * up to radius 100). Here the inner columns jump from the low z edge to the high one (RingWalk): the same cells looked
 * at, in the same order, with the same calls.
 */
@Mixin(value = ChunkGenerator.class, priority = dev.lull.optsupport.MixinTouch.WRAPPABLE)
public abstract class StructureRingWalkMixin {
    @Shadow
    private static Pair<BlockPos, Holder<Structure>> getStructureGeneratingAt(Set<Holder<Structure>> structures, LevelReader level,
            StructureManager manager, boolean skipKnown, StructurePlacement placement, ChunkPos pos) {
        throw new AssertionError();
    }

    /**
     * @author probe
     * @reason the ring's edge without walking its inside (RingWalk)
     */
    @Overwrite
    private static Pair<BlockPos, Holder<Structure>> getNearestGeneratedStructure(Set<Holder<Structure>> structures, LevelReader level,
            StructureManager manager, int x, int z, int radius, boolean skipKnown, long seed, RandomSpreadStructurePlacement placement) {
        int spacing = placement.spacing();
        for (int dx = -radius; dx <= radius; dx++) {
            boolean xEdge = dx == -radius || dx == radius;
            for (int dz = -radius; dz <= radius; dz = RingWalk.next(dz, radius, xEdge)) {
                if (xEdge || dz == -radius || dz == radius) {
                    ChunkPos pos = placement.getPotentialStructureChunk(seed, x + spacing * dx, z + spacing * dz);
                    Pair<BlockPos, Holder<Structure>> found = getStructureGeneratingAt(structures, level, manager, skipKnown, placement, pos);
                    if (found != null) return found;
                }
            }
        }
        return null;
    }
}
