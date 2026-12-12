package org.embeddedt.embeddium.render;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Parts Sleepium does in Embium's place, named in the property {@code sleepium.takes} that it sets while the mixin
 * plugins load. Read after that: from the plugin's mixin list and from code that runs in game.
 */
public final class SleepiumTakeovers {
    private static final Set<String> TAKEN = Set.of(System.getProperty("sleepium.takes", "").split(","));

    private SleepiumTakeovers() {}

    /** set by Sleepium's builder mixin when its quad drawing applies; null otherwise */
    public static QuadSink quads;

    @SuppressWarnings("unchecked")
    public static boolean takes(String what) {
        if (!TAKEN.contains(what)) return false;
        // Sleepium's answer whether its replacement really applies (it gives way to third mods)
        return !(System.getProperties().get("sleepium.takes.applies") instanceof Predicate<?> applies) || ((Predicate<String>) applies).test(what);
    }
}
