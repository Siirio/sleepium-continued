package dev.lull.optsupport;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Next to a Sodium-based renderer (mod id {@code embeddium}) the switches that draw by their own means start off
 * ({@code sleepium/renderer-off.txt}), so nothing competes with the renderer and Emberlens. The player's file and launch
 * flags still win: each of them can be switched on to compare.
 */
public final class RendererRules {
    private RendererRules() {}

    private static Set<String> off, replaced;

    public static synchronized boolean offByDefault(String key) {
        if (off == null) off = load("renderer-off.txt");
        return off.contains(key);
    }

    /** works on drawing Embium replaces: switching it on changes nothing, so the settings screen does not offer it */
    public static synchronized boolean replaced(String key) {
        if (replaced == null) replaced = load("renderer-replaced.txt");
        return replaced.contains(key);
    }

    private static Set<String> load(String file) {
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        if (mods == null || mods.getModFileById("embeddium") == null) return Set.of();
        try (var in = RendererRules.class.getResourceAsStream("/sleepium/" + file)) {
            if (in == null) throw new IllegalStateException("sleepium/" + file + " is missing from the jar");
            Set<String> keys = new HashSet<>();
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R"))
                if (!line.isBlank() && !line.startsWith("#")) keys.add(line.trim());
            System.out.println("[sleep/opt] chunk renderer present: " + keys.size() + " switches in " + file);
            return keys;
        } catch (IOException e) {
            throw new IllegalStateException("sleepium/" + file + " cannot be read", e);
        }
    }
}
