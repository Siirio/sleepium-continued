package dev.lull.unit;

import dev.lull.nat.NativeLoader;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.stream.Stream;

/** Checks of dev.lull.nat: the loader's refusals. */
public final class NativeChecks {
    private NativeChecks() {}

    public static void run() {
        try {
            loaderFallbacks();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void loaderFallbacks() throws IOException {
        Path folder = Files.createTempDirectory("sleepium-native-check");
        try {
            byte[] junk = "not a library".getBytes(StandardCharsets.UTF_8);
            List<Path> linked = new ArrayList<>();
            Consumer<Path> record = linked::add;
            LongSupplier right = () -> NativeLoader.SELF_TEST_ANSWER;

            check(reason(host(true, "Windows 11", "amd64", folder, record, right), junk).contains("switched off"),
                    "forced off");
            check(reason(host(false, "Linux", "amd64", folder, record, right), junk).contains("Windows"), "wrong OS");
            check(reason(host(false, "Windows 11", "aarch64", folder, record, right), junk).contains("x86-64"),
                    "wrong architecture");
            check(reason(host(false, "Windows 11", "amd64", folder, record, right), null).contains("no library"),
                    "missing");
            check(linked.isEmpty(), "nothing linked after a refusal");

            if (System.getProperty("os.name").startsWith("Windows")) {
                String corrupt = reason(host(false, "Windows 11", "amd64", folder, NativeLoader::link, right), junk);
                check(corrupt.contains("UnsatisfiedLinkError"), "corrupt library: " + corrupt);
            }

            check(host(false, "Windows 11", "amd64", folder, record, right).load(junk).isEmpty(), "answer matches");
            Path extracted = linked.get(0);
            check(extracted.getFileName().toString().matches("sleepium_native-[0-9a-f]{64}\\.dll"), "hash-named");
            Files.writeString(extracted, "changed on disk");
            check(host(false, "Windows 11", "amd64", folder, record, right).load(junk).isEmpty(), "extracted again");
            check(Arrays.equals(Files.readAllBytes(extracted), junk), "changed file replaced");

            check(reason(host(false, "Windows 11", "amd64", folder, record, () -> 7L), junk).contains("self-test"),
                    "self-test mismatch");
            LongSupplier unbound = () -> {
                throw new UnsatisfiedLinkError("no such symbol");
            };
            check(reason(host(false, "Windows 11", "amd64", folder, record, unbound), junk).contains("no such symbol"),
                    "missing symbol");
            Path notAFolder = Files.writeString(folder.resolve("file"), "x");
            check(!reason(host(false, "Windows 11", "amd64", notAFolder, record, right), junk).isEmpty(),
                    "folder cannot be made");
        } finally {
            delete(folder);
        }
    }

    private static NativeLoader.Host host(boolean disabled, String os, String arch, Path folder, Consumer<Path> link,
            LongSupplier selfTest) {
        return new NativeLoader.Host(disabled, os, arch, folder, link, selfTest, () -> null, () -> 0);
    }

    private static String reason(NativeLoader.Host host, byte[] library) {
        return host.load(library).orElseThrow(() -> new AssertionError("loaded, expected a refusal"));
    }

    private static void delete(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                // a library that did link stays locked until the JVM ends
                file.toFile().delete();
            }
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
