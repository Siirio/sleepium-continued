package dev.lull.opt;

import dev.lull.optsupport.AmbientCells;
import dev.lull.optsupport.ClientCounters;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import java.util.function.Predicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * exp/ambient-skip (client): doAnimateTick asks the biome of every random position it samples (twice 667 per tick) only
 * for its ambient particle. When no loaded chunk has a biome with one (AmbientChunksMixin), every answer is "none": the
 * position's biome comes from a loaded chunk's palette or, for unloaded chunks, is plains. Then a biome without ambient
 * particle stands in, and the fuzzed zoom lookup is skipped. No random number is drawn either way (canSpawn only runs
 * when there is a particle).
 * <p>Where some loaded chunk does have one (-Dlab.opt.AmbientCellSkip): the same stand-in answers every position whose
 * biome can only come from sections without such a biome (AmbientCells), read from the live palettes at each call.
 */
@Mixin(ClientLevel.class)
public abstract class AmbientParticleSkipMixin {
    @Unique private static final boolean sleep$CELLS = Boolean.getBoolean("lab.opt.AmbientCellSkip");
    @Unique private static final Predicate<Holder<Biome>> sleep$HAS_PARTICLE = h -> h.value().getAmbientParticle().isPresent();
    /** their uniform-section lookup (its mixin is cancelled for ours), null without it */
    @Unique private static final java.lang.invoke.MethodHandle sleep$THEIRS =
            dev.lull.optsupport.BonsArbiter.animateTickBiome(ClientLevel.class, BlockPos.class, Holder.class);
    @Unique private final AmbientCells.Sections sleep$sections = this::sleep$sectionMayHave;
    @Unique private Holder<Biome> sleep$none;
    @Unique private long sleep$tick = Long.MIN_VALUE;
    @Unique private boolean sleep$any;

    @Redirect(method = "doAnimateTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> sleep$biome(ClientLevel level, BlockPos pos) {
        long t = ClientCounters.ambientVersion;   // bumped at every chunk load, biome update and drop
        if (t != sleep$tick) {
            sleep$tick = t;
            sleep$any = ((ClientCounters.AmbientChunks) level.getChunkSource()).sleep$anyAmbient();
        }
        if (!sleep$any || sleep$CELLS) {
            Holder<Biome> none = sleep$none;
            if (none == null) {
                none = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
                if (none.value().getAmbientParticle().isPresent()) none = null;   // datapack gave plains particles
                sleep$none = none;
            }
            if (none != null && (!sleep$any || !AmbientCells.mayHave(pos.getX(), pos.getY(), pos.getZ(),
                    level.getMinSection(), level.getMaxSection() - 1, sleep$sections))) {
                ClientCounters.biomeSkips++;
                return none;
            }
        }
        if (sleep$THEIRS == null) return level.getBiome(pos);
        try {
            return (Holder<Biome>) sleep$THEIRS.invokeExact(level, pos);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** what LevelReader.getNoiseBiome reads for a quart of this section: the chunk's palette, else the uncached biome */
    @Unique
    private boolean sleep$sectionMayHave(int x, int y, int z) {
        ClientLevel level = (ClientLevel) (Object) this;
        ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.BIOMES, false);
        if (chunk == null) return sleep$HAS_PARTICLE.test(level.getUncachedNoiseBiome(x << 2, y << 2, z << 2));
        if (chunk instanceof EmptyLevelChunk) return true;   // answers without its sections
        return chunk.getSection(chunk.getSectionIndexFromSectionY(y)).getBiomes().maybeHas(sleep$HAS_PARTICLE);
    }
}
