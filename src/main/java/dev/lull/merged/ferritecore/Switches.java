package dev.lull.merged.ferritecore;

/** -Dlab.merged.ferritecore.&lt;name&gt;=true (defaults.txt). Read after FerritePlugin has set the jar's defaults. */
public final class Switches {
    public static final boolean NEIGHBORS = on("neighbors");
    public static final boolean PROPERTY_MAPS = on("propertymaps");

    private Switches() {}

    static boolean on(String name) {
        return Boolean.getBoolean("lab.merged.ferritecore." + name);
    }
}
