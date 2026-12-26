package dev.lull.nat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads the library packed in the jar, once, at startup: platform, processor (x86-64-v3: AVX2 and FMA), the SHA-256 the
 * build recorded for it, the self-test with the recorded vanilla results. A computer the library is not built for
 * ({@link #hardwareProblem}) runs without the native hooks, on the game's own Java code. On a computer it is built for,
 * a library that does not load or fails its self-test stops the game with the reason. These checks cost milliseconds,
 * once; nothing here runs per call.
 */
public final class NativeLoader {
    /** The library of the running platform, or the Windows one's name where the jar has none. */
    public static final String RESOURCE = resource(System.getProperty("os.name"), System.getProperty("os.arch"));
    /** The SHA-256 of the library, written by the build beside it. */
    public static final String RESOURCE_HASH = RESOURCE + ".sha256";
    /** what {@link #supportedPlatform} accepts, for messages */
    public static final String PLATFORMS = "Windows x86-64, macOS on Apple silicon and macOS x86-64";
    public static final String SWITCH = "sleep.native";
    /** The library's ABI version in the high half. */
    public static final long SELF_TEST_ANSWER = 10L << 32;

    private NativeLoader() {}

    /** The platforms this jar holds a library for. Never throws; null and empty are "no". */
    public static boolean supportedPlatform(String osName, String osArch) {
        if (osName == null || osArch == null) return false;
        boolean x64 = osArch.equals("amd64") || osArch.equals("x86_64");
        return osName.startsWith("Windows") ? x64 : osName.startsWith("Mac") && (x64 || osArch.equals("aarch64"));
    }

    /** Where the jar holds the platform's library. */
    static String resource(String osName, String osArch) {
        if (osName != null && osName.startsWith("Mac")) {
            return "/natives/macos-" + ("aarch64".equals(osArch) ? "aarch64" : "x86_64") + "/libsleepium_native.dylib";
        }
        return "/natives/windows-x86_64/sleepium_native.dll";
    }

    /** {@link #supportedPlatform} for the running JVM. */
    public static boolean supportedPlatform() {
        return supportedPlatform(System.getProperty("os.name"), System.getProperty("os.arch"));
    }

    /**
     * Why this computer cannot run the library (no build for its system, or a processor without x86-64-v3), else null.
     * Does not load the library. The first call writes the reason to the log.
     */
    public static String hardwareProblem() {
        return Hardware.PROBLEM;
    }

    private static final class Hardware {
        static final String PROBLEM = find();

        private static String find() {
            String os = System.getProperty("os.name"), arch = System.getProperty("os.arch");
            String problem = !supportedPlatform(os, arch) ? "there is no native library for " + os + " " + arch
                    : "aarch64".equals(arch) ? null : cpuProblem(NativeLoader::vmOption);
            if (problem != null) {
                LoggerFactory.getLogger("sleep").warn("[sleep/native] switched off on this computer: {}. Off: native terrain "
                        + "noise, native section walk, native compression, native texture blending. The game runs them in Java.",
                        problem);
            }
            return problem;
        }
    }

    /** True when the library is loaded and passed its self-test. The first call loads it. */
    public static boolean available() {
        return State.FAILURE == null;
    }

    /** The reason the library is unusable, or null when it is loaded. */
    public static String failure() {
        return State.FAILURE;
    }

    /** Stops the game with a clear error unless the library is loaded and passed its self-test. */
    public static void require(String feature) {
        if (State.FAILURE != null) {
            throw new NativeRequiredException(feature + " needs Sleepium's native library and there is no Java fallback. "
                    + "The library is not usable: " + State.FAILURE
                    + ". Supported: " + PLATFORMS + "; an x86-64 processor needs AVX2 and FMA.");
        }
    }

    /** The native layer is required and not usable. */
    public static final class NativeRequiredException extends IllegalStateException {
        public NativeRequiredException(String message) {
            super(message);
        }
    }

    /** The real link step, System.load from this class's loader: the natives of this package bind to that loader. */
    public static void link(Path library) {
        System.load(Objects.requireNonNull(library, "library").toAbsolutePath().toString());
    }

    /** Where and how to load: the game uses its own system, the checks use made-up ones. */
    public record Host(boolean disabled, String osName, String osArch, Path directory, Consumer<Path> link,
            LongSupplier selfTest, Supplier<String> cpuProblem, IntSupplier selfTestDetail) {
        public Host {
            Objects.requireNonNull(osName, "osName");
            Objects.requireNonNull(osArch, "osArch");
            Objects.requireNonNull(directory, "directory");
            Objects.requireNonNull(link, "link");
            Objects.requireNonNull(selfTest, "selfTest");
            Objects.requireNonNull(cpuProblem, "cpuProblem");
            Objects.requireNonNull(selfTestDetail, "selfTestDetail");
        }

        /**
         * Extracts, verifies, links and self-tests the library. Empty when it is ready, else why it stays off.
         *
         * @param library the DLL's bytes, or null when the jar has none
         */
        public Optional<String> load(byte[] library) {
            return load(library, null);
        }

        /** @param recordedHash the SHA-256 the build recorded for {@code library}, or null to skip that check */
        public Optional<String> load(byte[] library, byte[] recordedHash) {
            if (disabled) return Optional.of("switched off by -D" + SWITCH + "=false");
            if (!supportedPlatform(osName, osArch)) {
                return Optional.of("built for " + PLATFORMS + " only, this is " + osName + " " + osArch);
            }
            // before the library is linked: its code uses AVX2 and FMA everywhere
            String cpu = "aarch64".equals(osArch) ? null : cpuProblem.get();
            if (cpu != null) return Optional.of(cpu);
            if (library == null) return Optional.of("no library in the jar");
            if (recordedHash != null && !Arrays.equals(sha256(library), recordedHash)) {
                return Optional.of("the library in the jar has SHA-256 " + HexFormat.of().formatHex(sha256(library))
                        + " but the build recorded " + HexFormat.of().formatHex(recordedHash) + " (damaged or replaced jar)");
            }
            try {
                link.accept(extract(library, directory));
                long answer = selfTest.getAsLong();
                if (answer != SELF_TEST_ANSWER) {
                    return Optional.of("self-test failed (" + selfTestReason(selfTestDetail.getAsInt()) + "), answer 0x"
                            + Long.toHexString(answer) + " instead of 0x" + Long.toHexString(SELF_TEST_ANSWER));
                }
                return Optional.empty();
            } catch (IOException | UnsatisfiedLinkError | SecurityException e) {
                return Optional.of(e.toString());
            }
        }
    }

    static String selfTestReason(int detail) {
        return switch (detail) {
            case 0 -> "kernels agree with the recorded vanilla results, the library is another version";
            case 1 -> "this processor lacks x86-64-v3 (AVX2, FMA, BMI1, BMI2, LZCNT, MOVBE, F16C)";
            case 2 -> "the recorded vectors inside the library are damaged";
            case 3 -> "the normal noise kernel gives other bits than vanilla's";
            case 4 -> "the blended noise kernel gives other bits than vanilla's";
            case 5 -> "the section walk gives another queue than Embium's Java walk";
            case 6 -> "the density column kernel gives other bits than vanilla's density functions";
            default -> "the library failed with code " + detail;
        };
    }

    /**
     * The HotSpot view of the processor: the VM runs AVX2 (UseAVX 2 or more) and FMA, and BMI1, BMI2 and LZCNT, only when
     * the processor and the system have them. Null when all are there, else what is missing.
     */
    static String cpuProblem(java.util.function.Function<String, String> vmOption) {
        String[][] needs = {{"UseAVX", "AVX2"}, {"UseFMA", "FMA"}, {"UseBMI1Instructions", "BMI1"},
                {"UseBMI2Instructions", "BMI2"}, {"UseCountLeadingZerosInstruction", "LZCNT"}};
        for (String[] need : needs) {
            String value = vmOption.apply(need[0]);
            boolean ok = value != null && (need[0].equals("UseAVX") ? parseOr(value, 0) >= 2 : value.equals("true"));
            if (!ok) {
                return "this processor or JVM setting lacks " + need[1] + " (" + need[0] + "=" + value
                        + "); the library is built for x86-64-v3, a Haswell or newer processor";
            }
        }
        return null;
    }

    private static int parseOr(String value, int otherwise) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    private static String vmOption(String name) {
        try {
            return java.lang.management.ManagementFactory.getPlatformMXBean(com.sun.management.HotSpotDiagnosticMXBean.class)
                    .getVMOption(name).getValue();
        } catch (RuntimeException | java.io.IOError e) {
            return null;
        }
    }

    /** The file named by the SHA-256 of {@code library}, written unless it already holds exactly those bytes. */
    private static Path extract(byte[] library, Path directory) throws IOException {
        byte[] hash = sha256(library);
        String suffix = System.getProperty("os.name", "").startsWith("Mac") ? ".dylib" : ".dll";
        Path file = directory.resolve("sleepium_native-" + HexFormat.of().formatHex(hash) + suffix);
        if (holds(file, hash)) return file;
        Files.createDirectories(directory);
        Path partial = Files.createTempFile(directory, "partial-", ".tmp");
        try {
            Files.write(partial, library);
            Files.move(partial, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
        if (!holds(file, hash)) throw new IOException("SHA-256 mismatch after extracting " + file);
        return file;
    }

    private static boolean holds(Path file, byte[] hash) throws IOException {
        return Files.isRegularFile(file) && Arrays.equals(sha256(Files.readAllBytes(file)), hash);
    }

    private static byte[] sha256(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java runtime has SHA-256", e);
        }
    }

    private static final class State {
        /** null when loaded, else why not */
        static final String FAILURE = loadFromJar();

        private static String loadFromJar() {
            Logger log = LoggerFactory.getLogger("sleep");
            Host host = new Host("false".equalsIgnoreCase(System.getProperty(SWITCH)),
                    System.getProperty("os.name"), System.getProperty("os.arch"),
                    Path.of(System.getProperty("java.io.tmpdir"), "sleepium-native"), NativeLoader::link,
                    Natives::selfTest, () -> cpuProblem(NativeLoader::vmOption), Natives::selfTestDetail);
            Optional<String> failure;
            try (InputStream in = NativeLoader.class.getResourceAsStream(RESOURCE);
                    InputStream hash = NativeLoader.class.getResourceAsStream(RESOURCE_HASH)) {
                byte[] recorded = hash == null ? null : HexFormat.of().parseHex(new String(hash.readAllBytes(),
                        java.nio.charset.StandardCharsets.US_ASCII).trim());
                failure = hash == null && in != null ? Optional.of("the jar records no SHA-256 for its library")
                        : host.load(in == null ? null : in.readAllBytes(), recorded);
            } catch (IOException | IllegalArgumentException e) {
                failure = Optional.of("cannot read " + RESOURCE + ": " + e);
            }
            if (failure.isPresent()) {
                log.error("[sleep/native] not usable: {}", failure.get());
                return failure.get();
            }
            log.info("[sleep/native] loaded and self-tested ({})", RESOURCE);
            NativeStats.start();
            return null;
        }
    }
}
