package dev.lull.startup;

import dev.lull.optsupport.IrisCaches;
import dev.lull.optsupport.SearchIndexCache;
import dev.lull.optsupport.ShaderBinaryCache;
import dev.lull.optsupport.TexturePrebuild;
import dev.lull.optsupport.ZipListing;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * One block of log lines when the menu is first up: the time from the JVM start, and what the caches of this mod did
 * during the start (hits and misses), so a cache that never hit shows. Read only.
 */
public final class StartupSummary {
    private StartupSummary() {}

    public static void print() {
        StringBuilder out = new StringBuilder("menu reached; caches during the start:");
        out.append("\n    texture prebuild: ").append(guard(() -> TexturePrebuild.listed() + " listed from earlier runs, "
                + TexturePrebuild.prebuilt + " decoded ahead, " + TexturePrebuild.taken + " taken by the render thread, "
                + TexturePrebuild.learnedNow + " new this run"));
        out.append("\n    shader program binaries: ").append(guard(() -> ShaderBinaryCache.hits + " restored from a file, "
                + ShaderBinaryCache.misses + " linked with no usable file, " + ShaderBinaryCache.queued + " handed to the writer"));
        out.append("\n    shader mod's GLSL results: ").append(guard(() -> IrisCaches.glslHits + " hits, " + IrisCaches.glslMisses + " misses"));
        out.append("\n    shader mod's linked programs: ").append(guard(() -> IrisCaches.programHits + " hits, " + IrisCaches.programMisses
                + " misses, " + IrisCaches.programRefused + " refused by the driver"));
        out.append("\n    resource pack zip index: ").append(guard(() -> ZipListing.PACKS.sum() + " packs indexed (" + ZipListing.ENTRIES.sum()
                + " entries read), " + ZipListing.ANSWERS.sum() + " listings answered from the index"));
        out.append("\n    search index cache (suffix array sorts, EMI and creative search; counted until now, EMI sorts at world join): ")
                .append(guard(() -> SearchIndexCache.HITS + " read from file, " + SearchIndexCache.MISSES + " sorted and kept, "
                        + SearchIndexCache.WRITTEN + " files written, " + SearchIndexCache.REFUSED + " files refused, "
                        + SearchIndexCache.MISMATCHES + " verify mismatches"));
        out.append("\n    cache folder: ").append(guard(StartupSummary::folder));
        StartupMarks.line(out.toString());
    }

    private interface Reading {
        String get() throws Throwable;
    }

    private static String guard(Reading reading) {
        try {
            return reading.get();
        } catch (Throwable unavailable) {
            return "not read (" + unavailable + ")";
        }
    }

    private static String folder() throws IOException {
        Path root = FMLPaths.GAMEDIR.get().resolve("sleepium-cache");
        if (!Files.isDirectory(root)) return root + " does not exist";
        StringBuilder out = new StringBuilder(root.toString());
        try (Stream<Path> top = Files.list(root)) {
            for (Path entry : top.sorted().toList()) {
                long[] count = new long[2];
                if (Files.isDirectory(entry)) {
                    try (Stream<Path> all = Files.walk(entry)) {
                        all.filter(Files::isRegularFile).forEach(f -> {
                            count[0]++;
                            try {
                                count[1] += Files.size(f);
                            } catch (IOException ignored) {
                            }
                        });
                    }
                } else {
                    count[0] = 1;
                    count[1] = Files.size(entry);
                }
                out.append("; ").append(entry.getFileName()).append(": ").append(count[0]).append(" files, ")
                        .append(count[1] / 1024).append(" KiB");
            }
        }
        return out.toString();
    }
}
