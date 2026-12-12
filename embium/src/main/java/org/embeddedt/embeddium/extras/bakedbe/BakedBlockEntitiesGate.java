package org.embeddedt.embeddium.extras.bakedbe;

import net.minecraftforge.fml.loading.LoadingModList;

/** Whether the baking runs at all. Names no game class: the mixin config asks before the game is loaded. */
public final class BakedBlockEntitiesGate {
    /**
     * The mod this is ported from, then the add-ons it has a part for that Embium does not carry: next to one of them
     * its chests or pipes could be baked with the wrong look, so everything is drawn as without the port.
     */
    public static final String[] YIELDS_TO = {"obe", "amendments", "bclib", "biomesoplenty", "carved_wood",
            "clayworks", "ecologics", "everycomp", "framedblocks", "ironchest", "lolmcv", "lootr", "pipez",
            "twilightforest", "vanillin"};

    private BakedBlockEntitiesGate() {}

    public static boolean active() {
        for (String mod : YIELDS_TO) {
            if (LoadingModList.get().getModFileById(mod) != null) return false;
        }
        return true;
    }
}
