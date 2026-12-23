package dev.lull.optsupport;

/**
 * Which chunk sections can give the biome of one block position. BiomeManager.getBiome answers with the noise biome of
 * one of the 8 quart corners around the block (cell (pos - 2) >> 2 and the next one on each axis), so when none of the
 * sections holding those corners can hold a biome of some kind, the answer is not of that kind either. The fiddle
 * offsets only choose among the 8 corners and are not needed.
 */
public final class AmbientCells {
    /** whether the section may hold a biome of the kind asked for ("may": a stale palette entry is a yes) */
    public interface Sections {
        boolean mayHave(int sectionX, int sectionY, int sectionZ);
    }

    private AmbientCells() {}

    /**
     * @param minSection lowest section of the level; a corner above or below it is read from the nearest section, as
     *                   ChunkAccess.getNoiseBiome clamps the height
     * @param maxSection highest section of the level (inclusive)
     */
    public static boolean mayHave(int x, int y, int z, int minSection, int maxSection, Sections sections) {
        // block -> quart corner -> section: a section is 4 quarts
        int qx = (x - 2) >> 2, qy = (y - 2) >> 2, qz = (z - 2) >> 2;
        int x1 = (qx + 1) >> 2, z1 = (qz + 1) >> 2;
        int y0 = Math.max(minSection, Math.min(maxSection, qy >> 2));
        int y1 = Math.max(minSection, Math.min(maxSection, (qy + 1) >> 2));
        for (int sx = qx >> 2; sx <= x1; sx++)
            for (int sz = qz >> 2; sz <= z1; sz++)
                for (int sy = y0; sy <= y1; sy++)
                    if (sections.mayHave(sx, sy, sz)) return true;
        return false;
    }
}
