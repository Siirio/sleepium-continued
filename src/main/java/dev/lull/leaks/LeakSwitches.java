package dev.lull.leaks;

import java.util.Map;
import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/**
 * -Dlab.merged.leaks.&lt;name&gt;=true (defaults.txt), one per mechanism. The AllTheLeaks-class ones ({@link #fix}) give
 * way when AllTheLeaks is installed; the release of Sleepium's own static roots ({@link #on}) does not, as no other mod
 * can do it.
 */
public final class LeakSwitches {
    public static final String PREFIX = "lab.merged.leaks.";

    private LeakSwitches() {}

    public static boolean on(String name) {
        return Boolean.getBoolean(PREFIX + name);
    }

    public static boolean fix(String name) {
        return on(name) && !installed("alltheleaks");
    }

    /** switch and mod of what {@link Tracked} serves: asked by the mixin plugin, which must not load that class */
    static final Map<String, String> TRACKED = Map.of("citadel", "citadel", "cyclopscore", "cyclopscore", "emiloot", "emi_loot",
            "betterf3", "betterf3", "jeresources", "jeresources", "pneumaticcraft", "pneumaticcraft", "jei", "jei", "ldlib", "ldlib",
            "easyvillagers", "easy_villagers");

    /** false when the mod is absent; its version is read up to the first "+" or "-" */
    static boolean olderThan(String mod, String version) {
        LoadingModList mods = LoadingModList.get();
        return mods != null && mods.getMods().stream().filter(info -> info.getModId().equals(mod)).anyMatch(info ->
                new DefaultArtifactVersion(info.getVersion().toString().split("[+-]")[0])
                        .compareTo(new DefaultArtifactVersion(version)) < 0);
    }

    static boolean installed(String mod) {
        LoadingModList mods = LoadingModList.get();
        return mods != null && mods.getModFileById(mod) != null;
    }
}
