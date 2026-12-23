package dev.lull.optsupport;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Whose fix stays when several mods claim one job. The order is the user's rule (2026-12-22): Embium, BadOptimizations,
 * Radium, then every other mod by the size rule - a "big" mod has many downloads and a release at least every 2-5 months
 * (maintained mods first, by downloads; stale ones after Sleepium). Sleepium sits where its own numbers put it: maintained
 * (upstream v1.4.13-v1.4.20, 2026-11-26..30) with almost no downloads.
 * <p>
 * What it decides: a mod ranked above Sleepium keeps its job and ours gives way; a mod Sleepium does not know ranks above
 * it (the safe default, as before). Sleepium never cancels or overrides a mod ranked above it: the rules
 * {@code sleep.yield.<Mixin>=never} and {@code sleep.mod.<id>.giveWay=never} still apply over mods ranked below Sleepium and
 * over nothing else, unless {@link #OVERRIDE_PROPERTY} is set. Embium's jobs that Sleepium used to take over
 * ({@link Takeovers}) stay with Embium unless {@link #TAKEOVER_PROPERTY} is set.
 * <p>
 * Data: Modrinth API, 1.20.1 and Forge only, read 2026-12-22 (downloads = the sum over those versions; "last" = newest
 * such release). Sources and the full table: goals/g-20261222-1-3-8/research/C-ranking.md.
 */
public final class ModPriority {
    private ModPriority() {}

    /** {@code -Dsleep.arbiter.allowOverride=true}: a "never" rule may take a mod ranked above Sleepium out (the old behavior) */
    public static final String OVERRIDE_PROPERTY = "sleep.arbiter.allowOverride";
    /** {@code -Dsleep.arbiter.allowTakeovers=true}: Sleepium takes Embium's duplicated jobs over (the old behavior) */
    public static final String TAKEOVER_PROPERTY = "sleep.arbiter.allowTakeovers";

    /** one mod's place: rank (1 = first), 1.20.1 Forge downloads (-1 = no public number), last 1.20.1 Forge release, maintained */
    public record Entry(String modId, int rank, long downloads, String last, boolean maintained, String note) {}

    /** the order; a mod id may have several names (Forge mod id of the file) */
    private static final Entry[] TABLE = {
            new Entry("embeddium", 1, -1, "local fork", true, "Embium, the user's Embeddium fork: first by decree"),
            new Entry("badoptimizations", 2, 19_763_292L, "2026-11-28", true, "second by decree; not installed in the pack"),
            new Entry("radium", 3, 7_041_150L, "2024-09-09", false, "third by decree; bundled in the Sleepium jar (Radium Re-Reforged 0.15.0)"),
            new Entry("lithium", 3, 7_041_150L, "2024-09-09", false, "Radium's id when it provides lithium"),
            new Entry("oculus", 4, -1, "2026-12-12 (GitHub push)", true, "Emberlens; no public release numbers, kept above Sleepium"),
            new Entry("iris", 4, -1, "2026-12-12 (GitHub push)", true, "Emberlens under the other shader mod id"),
            new Entry("geckolib", 5, 32_050_291L, "2026-11-27", true, ""),
            new Entry("modernfix", 6, 29_669_140L, "2026-12-19", true, ""),
            new Entry("immediatelyfast", 7, 27_860_942L, "2026-12-14", true, ""),
            new Entry("fancymenu", 8, 26_833_998L, "2026-12-10", true, ""),
            new Entry("fabric_networking_api_v1", 9, 22_982_902L, "2026-08-13", true, "Forgified Fabric API"),
            new Entry("entity_texture_features", 10, 21_703_926L, "2026-12-20", true, ""),
            new Entry("entity_model_features", 11, 21_068_126L, "2026-12-20", true, ""),
            new Entry("moonlight", 12, 18_669_090L, "2026-12-21", true, ""),
            new Entry("waystones", 13, 7_123_319L, "2026-09-08", true, ""),
            new Entry("blueprint", 14, 6_862_092L, "2026-09-07", true, ""),
            new Entry("lithostitched", 15, 5_771_526L, "2026-11-07", true, ""),
            new Entry("biomeswevegone", 16, 4_674_595L, "2026-11-28", true, ""),
            new Entry("fusion", 17, 4_079_069L, "2026-12-18", true, ""),
            new Entry("vanillabackport", 18, 1_464_772L, "2026-10-25", true, ""),
            new Entry("moogs_structures", 19, 1_182_268L, "2026-12-20", true, ""),
            new Entry("particlerain", 20, 906_081L, "2026-12-14", true, ""),
            new Entry("particular", 21, 644_783L, "2026-12-18", true, ""),
            new Entry("the_sift", 22, 453_455L, "2026-11-21", true, ""),
            new Entry("quickskin", 23, 215_011L, "2026-12-21", true, ""),
            new Entry("punchy", 24, 207_193L, "2026-12-08", true, ""),
            new Entry("easegui", 25, 174_153L, "2026-11-13", true, ""),
            new Entry("icys_better_horses", 26, 16_610L, "2026-10-29", true, ""),
            new Entry("astemirlib_re", 27, 10_718L, "2026-12-15", true, ""),
            new Entry("offgrid", 28, 8_584L, "2026-11-21", true, ""),
            new Entry("sleepiumcontinued", 29, 30L, "2026-11-30", true, "this mod: upstream GitHub release assets, 2-11 downloads each"),
            new Entry("ferritecore", 30, 27_716_351L, "2023-10-22", false, "stale"),
            new Entry("cataclysm", 31, 17_325_667L, "2026-06-14", false, "stale"),
            new Entry("kiwi", 32, 13_118_989L, "2026-06-26", false, "stale"),
            new Entry("yungsapi", 33, 12_092_837L, "2024-09-30", false, "stale"),
            new Entry("alexscaves", 34, 11_675_824L, "2024-10-26", false, "stale"),
            new Entry("krypton", 35, 5_845_943L, "2026-06-07", false, "stale"),
            new Entry("natures_spirit", 36, 4_741_552L, "2025-09-04", false, "stale"),
            new Entry("pehkui", 37, 3_892_472L, "2024-06-02", false, "stale"),
            new Entry("kaleidoscope_end", 38, 2_606_021L, "2026-06-26", false, "stale"),
            new Entry("flashlightmod", 39, 55_638L, "2026-07-17", false, "stale"),
            new Entry("blastfromthepast", 40, 19_110L, "2025-10-30", false, "stale"),
    };

    private static final Map<String, Entry> BY_ID;
    static {
        java.util.HashMap<String, Entry> m = new java.util.HashMap<>();
        for (Entry e : TABLE) m.put(e.modId(), e);
        BY_ID = Map.copyOf(m);
    }

    /** Sleepium's own rank */
    public static final int SLEEPIUM = BY_ID.get("sleepiumcontinued").rank();

    /** the mods with no public number (no rank among the data-ranked ones): Sleepium yields to them as to an unknown mod */
    private static final Set<String> NO_DATA = Set.of("asterion", "snappy_blocks", "whitecap", "maps3d", "ydtwo", "jem_server");

    /** @return the rank of a mod id; a mod not in the table has none (0 = unknown, treated as above Sleepium) */
    public static int rank(String modId) {
        Entry e = BY_ID.get(modId.toLowerCase(Locale.ROOT));
        return e == null ? 0 : e.rank();
    }

    /** True when the mod's fix stays over Sleepium's: ranked above it, unknown, or without a public number. */
    public static boolean outranksSleepium(String modId) {
        int r = rank(modId);
        return r == 0 || r < SLEEPIUM;
    }

    /** one line for a log: "radium (rank 3)" or "foo (unranked: treated as above Sleepium)" */
    public static String describe(String modId) {
        int r = rank(modId);
        if (r == 0) return modId + (NO_DATA.contains(modId) ? " (no public numbers: treated as above Sleepium)" : " (unranked: treated as above Sleepium)");
        return modId + " (rank " + r + (r < SLEEPIUM ? ", above Sleepium" : ", below Sleepium") + ")";
    }

    /** True when every mod in the set may be taken out by a "never" rule (all of them ranked below Sleepium) or the override is set */
    public static boolean mayOverride(Set<String> mods) {
        if (Boolean.getBoolean(OVERRIDE_PROPERTY)) return true;
        for (String m : mods) if (outranksSleepium(m)) return false;
        return true;
    }

    /** True when Sleepium may take over jobs Embium does too (off by default: Embium is rank 1) */
    public static boolean takeoversAllowed() {
        return Boolean.getBoolean(TAKEOVER_PROPERTY);
    }

    /**
     * Our switches whose whole job Embium (rank 1) already does in its own mixins, so with Embium installed ours is
     * retired (not applied) unless the takeovers are allowed. Evidence per switch: docs/arbitration.md.
     */
    private static final Set<String> EMBIUM_DUPLICATES = Set.of("UniformDedupeMixin", "SpriteInterpolateMixin", "ShaderSamplerCacheMixin",
            "ShaderSamplerNamesMixin", "PoseStackPoolMixin");

    /**
     * @return why a mixin of ours is retired in favour of a higher-ranked mod, or null when it is not. Asked by the
     * mixin plugin before the conflict check, once per mixin; installed-mod checks only.
     */
    public static String retiredFor(String mixinSimpleName) {
        if (EMBIUM_DUPLICATES.contains(mixinSimpleName) && !takeoversAllowed() && Takeovers.embiumInstalled())
            return "its job is done by Embium (rank 1) and Sleepium does not take it over (-D" + TAKEOVER_PROPERTY + "=true brings the takeover back)";
        return null;
    }

    /** the table as lines, for the report */
    public static List<String> lines() {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (Entry e : TABLE)
            out.add(e.rank() + " " + e.modId() + " " + (e.downloads() < 0 ? "no number" : String.format(Locale.ROOT, "%,d", e.downloads())) + " " + e.last() + (e.maintained() ? " maintained" : " stale"));
        return out;
    }
}
