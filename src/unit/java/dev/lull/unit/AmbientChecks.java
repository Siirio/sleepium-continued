package dev.lull.unit;

import dev.lull.merged.compat.core.MissingClassMemo;
import dev.lull.optsupport.AmbientCells;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/** AmbientCellSkip against vanilla's own BiomeManager, and the kept class lookup of the Punchy patch. */
final class AmbientChecks {
    private static final int MIN_SECTION = -4, MAX_SECTION = 19;

    private AmbientChecks() {}

    static void run() throws ClassNotFoundException {
        skippedPositionsHaveNoParticle();
        missingClassAskedOnce();
    }

    /** a skipped position must be one where vanilla's zoomed lookup also gives a biome without particle */
    private static void skippedPositionsHaveNoParticle() {
        Holder<Biome> plain = holder("plain"), particle = holder("particle");
        Random random = new Random(20261216);
        int skipped = 0, kept = 0, particles = 0;
        for (int world = 0; world < 200; world++) {
            long salt = random.nextLong();
            int rarity = 1 + random.nextInt(400);
            // one biome per quart, the height clamped as ChunkAccess.getNoiseBiome clamps it
            BiomeManager.NoiseBiomeSource source = (x, y, z) -> isParticle(salt, rarity, x, clampQuart(y), z) ? particle : plain;
            BiomeManager zoom = new BiomeManager(source, random.nextLong());
            AmbientCells.Sections sections = (sx, sy, sz) -> {
                check(sy >= MIN_SECTION && sy <= MAX_SECTION, "only sections of the level are asked");
                for (int x = 0; x < 4; x++)
                    for (int y = 0; y < 4; y++)
                        for (int z = 0; z < 4; z++)
                            if (isParticle(salt, rarity, (sx << 2) + x, (sy << 2) + y, (sz << 2) + z)) return true;
                return false;
            };
            for (int i = 0; i < 2000; i++) {
                // around the origin (negative coordinates, section borders) and past the top and bottom of the level
                BlockPos pos = new BlockPos(random.nextInt(97) - 48, random.nextInt(480) - 112, random.nextInt(97) - 48);
                boolean vanilla = zoom.getBiome(pos) == particle;
                if (vanilla) particles++;
                if (AmbientCells.mayHave(pos.getX(), pos.getY(), pos.getZ(), MIN_SECTION, MAX_SECTION, sections)) kept++;
                else {
                    skipped++;
                    check(!vanilla, "a skipped position has no ambient particle: " + pos);
                }
            }
        }
        check(skipped > 10_000 && kept > 10_000 && particles > 1000, "both answers were exercised: " + skipped + "/" + kept + "/" + particles);
    }

    private static int clampQuart(int y) {
        return Math.max(MIN_SECTION * 4, Math.min(MAX_SECTION * 4 + 3, y));
    }

    private static boolean isParticle(long salt, int rarity, int x, int y, int z) {
        long h = (salt ^ BlockPos.asLong(x, y, z)) * 0x9E3779B97F4A7C15L;
        return Math.floorMod(h >>> 20, rarity) == 0;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Holder<Biome> holder(String name) {
        return (Holder) Holder.direct(name);
    }

    private static void missingClassAskedOnce() throws ClassNotFoundException {
        int[] searches = {0};
        MissingClassMemo memo = new MissingClassMemo();
        ClassNotFoundException first = null;
        for (int i = 0; i < 3; i++) {
            try {
                memo.find("no.such.Type", name -> {
                    searches[0]++;
                    return AmbientChecks.<Class<?>, RuntimeException>sneaky(new ClassNotFoundException(name));
                });
                check(false, "a missing class still fails");
            } catch (ClassNotFoundException e) {
                check(first == null || e == first, "the same failure again");
                first = e;
            }
        }
        check(searches[0] == 1, "a missing class is searched once");
        for (int i = 0; i < 2; i++)
            check(memo.find("java.lang.String", name -> {
                searches[0]++;
                return String.class;
            }) == String.class, "a found class is returned");
        check(searches[0] == 3, "a found class is asked for every time");
    }

    /** as Class.forName behind an Operation: a checked exception where none is declared */
    @SuppressWarnings("unchecked")
    private static <T, X extends Throwable> T sneaky(Throwable t) throws X {
        throw (X) t;
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
