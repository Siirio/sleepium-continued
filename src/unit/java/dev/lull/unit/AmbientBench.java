package dev.lull.unit;

import dev.lull.optsupport.AmbientCells;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.world.level.biome.BiomeManager;

/**
 * Time of one ambient-particle question in a level with no such biome near: the vanilla zoomed biome lookup against the
 * section test that replaces it. Both reach their chunk through a map, as the game does, but read plain arrays instead
 * of palettes, so these are lower bounds of both sides. Run: {@code gradlew --offline unitBench}
 */
public final class AmbientBench {
    private static final int POSITIONS = 1334;   // random positions of one client tick: 667 near and 667 far
    private static final int CHUNKS = 9, QUARTS = 64 * 4 * 4;

    private AmbientBench() {}

    public static void main(String[] args) {
        var chunks = new Long2ObjectOpenHashMap<byte[]>();
        for (int x = -CHUNKS; x <= CHUNKS; x++)
            for (int z = -CHUNKS; z <= CHUNKS; z++) chunks.put(key(x, z), new byte[QUARTS]);
        BiomeManager.NoiseBiomeSource source = (x, y, z) -> {
            byte[] chunk = chunks.get(key(x >> 2, z >> 2));
            chunk[(Math.max(0, Math.min(63, y)) << 4) | ((x & 3) << 2) | (z & 3)] &= 1;
            return null;
        };
        BiomeManager zoom = new BiomeManager(source, 20261216L);
        AmbientCells.Sections sections = (x, y, z) -> chunks.get(key(x, z))[Math.floorMod(y, 16) * 64] != 0;

        Random random = new Random(1);
        int[] p = new int[POSITIONS * 3];
        for (int i = 0; i < p.length; i += 3) {
            p[i] = random.nextInt(63) - 31;
            p[i + 1] = 64 + random.nextInt(63) - 31;
            p[i + 2] = random.nextInt(63) - 31;
        }
        var pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        double[] vanilla = new double[60], skip = new double[60];
        int sink = 0;
        for (int round = -40; round < 60; round++) {
            long start = System.nanoTime();
            for (int turn = 0; turn < 50; turn++)
                for (int i = 0; i < p.length; i += 3) if (zoom.getBiome(pos.set(p[i], p[i + 1], p[i + 2])) != null) sink++;
            long middle = System.nanoTime();
            for (int turn = 0; turn < 50; turn++)
                for (int i = 0; i < p.length; i += 3)
                    if (AmbientCells.mayHave(p[i], p[i + 1], p[i + 2], -4, 19, sections)) sink++;
            if (round >= 0) {
                vanilla[round] = (middle - start) / (50.0 * POSITIONS);
                skip[round] = (System.nanoTime() - middle) / (50.0 * POSITIONS);
            }
        }
        Arrays.sort(vanilla);
        Arrays.sort(skip);
        System.out.printf("vanilla getBiome %.1f ns per position [%.1f..%.1f], section test %.1f ns [%.1f..%.1f] (%d)%n",
                vanilla[30], vanilla[0], vanilla[59], skip[30], skip[0], skip[59], sink);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
