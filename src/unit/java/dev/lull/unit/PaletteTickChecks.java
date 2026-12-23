package dev.lull.unit;

import dev.lull.optsupport.BiomeTagValue;
import dev.lull.optsupport.RingWalk;
import java.util.ArrayList;
import java.util.List;

/** Checks of the locate ring walk and the biome tag names: {@link #run()}. */
public final class PaletteTickChecks {
    private PaletteTickChecks() {}

    public static void run() {
        for (int r = 0; r <= 12; r++) {
            List<String> square = new ArrayList<>(), jumped = new ArrayList<>();
            for (int x = -r; x <= r; x++) {
                boolean xEdge = x == -r || x == r;
                for (int z = -r; z <= r; z++)
                    if (xEdge || z == -r || z == r) square.add(x + " " + z);
                for (int z = -r; z <= r; z = RingWalk.next(z, r, xEdge))
                    if (xEdge || z == -r || z == r) jumped.add(x + " " + z);
            }
            check(square.equals(jumped), "ring " + r + ": the same cells in the same order");
        }
        check(BiomeTagValue.canonical("minecraft:is_forest").toString().equals("minecraft:is_forest"), "a full tag name");
        check(BiomeTagValue.canonical("is_forest") == null, "a name without namespace matches no tag's toString");
        check(BiomeTagValue.canonical(":is_forest") == null, "an empty namespace too");
        check(BiomeTagValue.canonical("Not A Tag") == null, "an unparsable name");
        check(BiomeTagValue.canonical(null) == null, "no name");
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
