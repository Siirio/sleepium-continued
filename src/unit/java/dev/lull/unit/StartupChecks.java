package dev.lull.unit;

import cpw.mods.jarhandling.SecureJar;
import dev.lull.startup.ChannelIdWarmup;
import dev.lull.startup.ModPackIndex;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.server.packs.PathPackResources;

/** Checks of dev.lull.startup against a jar made here: the index answers and lists as the jar itself does. */
public final class StartupChecks {
    private static final List<String> FILES = List.of(
            "assets/demo/models/block/a.json",
            "assets/demo/models/block/b.json",
            "assets/demo/models/item/c.json",
            "assets/demo/textures/Bad Name.png",
            "assets/demo/textures/d.png",
            "assets/demo/pack.txt");

    private StartupChecks() {}

    public static void run() {
        StartupMarkChecks.run();
        SearchCacheChecks.run();
        channelIds();
        try {
            Path folder = Files.createTempDirectory("sleepium-startup-check");
            Path jar = folder.resolve("demo.jar");
            try {
                try (FileSystem made = FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of("create", "true"))) {
                    for (String file : FILES) {
                        Path path = made.getPath(file);
                        Files.createDirectories(path.getParent());
                        Files.writeString(path, file);
                    }
                }
                try (FileSystem open = FileSystems.newFileSystem(jar, Map.of())) {
                    lookups(open);
                    listings(open.getPath("/assets/demo"));
                }
                modFileSystem(jar);
            } finally {
                Files.deleteIfExists(jar);
                Files.delete(folder);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void channelIds() {
        Thread warmup = ChannelIdWarmup.start().orElseThrow(() -> new AssertionError("startup check failed: no warmup thread"));
        try {
            warmup.join(60_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted while waiting for the channel id warmup", e);
        }
        check(!warmup.isAlive() && warmup.isDaemon(), "the warmup ends on a daemon thread");
        check(ChannelIdWarmup.start().isEmpty(), "warmed up once");
    }

    /** the file system Forge mounts a mod jar as */
    private static void modFileSystem(Path jar) throws IOException {
        SecureJar mod = SecureJar.from(jar);
        Path root = mod.getRootPath();
        try {
            check(ModPackIndex.covers(root.resolve("assets")), "a mod jar's file system is covered");
            check(ModPackIndex.exists(root.resolve("assets/demo/models/block/a.json")), "mod jar: a file exists");
            check(ModPackIndex.exists(root.resolve("assets").resolve("demo").resolve("models")), "mod jar: a folder exists");
            check(!ModPackIndex.exists(root.resolve("assets/demo/models/block/z.json")), "mod jar: a missing file does not");
            listings(root.resolve("assets").resolve("demo").toAbsolutePath());
        } finally {
            root.getFileSystem().close();
        }
    }

    private static void lookups(FileSystem jar) {
        check(ModPackIndex.exists(jar.getPath("assets/demo/models/block/a.json")), "a file of the jar exists");
        check(ModPackIndex.exists(jar.getPath("/assets/demo/models")), "a folder of the jar exists");
        check(!ModPackIndex.exists(jar.getPath("assets/demo/models/block/z.json")), "a missing file does not");
        check(!ModPackIndex.exists(jar.getPath("assets/other/models/block/a.json")), "a missing namespace does not");
        check(!ModPackIndex.exists(jar.getPath("assets/demo/Models/block/a.json")), "names keep their case");
        check(!ModPackIndex.exists(jar.getPath("assets/demo/pack.txt/deeper")), "nothing is inside a file");
        check(ModPackIndex.exists(jar.getPath("assets/demo/models/../pack.txt"))
                == Files.exists(jar.getPath("assets/demo/models/../pack.txt")), "a path with .. is the jar's own answer");
        check(!ModPackIndex.covers(jar.getPath("assets")), "only Forge's mod file systems are indexed in the game");
    }

    private static void listings(Path namespace) {
        check(sorted(listed(namespace, List.of("models"), true)).equals(
                        List.of("demo:models/block/a.json", "demo:models/block/b.json", "demo:models/item/c.json")),
                "a listing holds every file below the folder");
        check(listed(namespace, List.of("textures"), true).equals(List.of("demo:textures/d.png")),
                "a name no resource location allows is left out");
        check(listed(namespace, List.of("sounds"), true).isEmpty(), "a missing folder lists nothing");
        for (List<String> parts : List.of(List.of("models"), List.of("models", "block"), List.of("textures"),
                List.of("pack.txt"), List.of("models", "block", "a.json"), List.of("sounds"))) {
            check(listed(namespace, parts, true).equals(listed(namespace, parts, false)),
                    "the same files in the same order as the game's own walk: " + parts);
        }
    }

    private static List<String> listed(Path namespace, List<String> parts, boolean indexed) {
        List<String> found = new ArrayList<>();
        if (indexed) {
            ModPackIndex.list("demo", namespace, parts, (location, data) -> found.add(location.toString()));
        } else {
            PathPackResources.listPath("demo", namespace, parts, (location, data) -> found.add(location.toString()));
        }
        return found;
    }

    private static List<String> sorted(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        Collections.sort(copy);
        return copy;
    }

    private static void check(boolean passed, String claim) {
        if (!passed) throw new AssertionError("startup check failed: " + claim);
    }
}
