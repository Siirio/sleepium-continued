package dev.lull.unit;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Wave 1 checks (spec: workstations/SleepiumContinued/goals/wave1-test-spec.md): the scene guard (W1), the
 * platform gate (W2) and, through QuadSortChecks, the HUD quad sort (H1). The code under test is reached by reflection so this file compiles before that code exists and
 * a missing class or method shows up as a readable failure of the check, not as a build error of every other check.
 * Run alone: {@code gradlew --offline unitWave1}.
 */
public final class Wave1Checks {
    private Wave1Checks() {}

    private static final String GUARD = "dev.lull.evidence.SceneGuard";
    private static final String LOADER = "dev.lull.nat.NativeLoader";
    private static final String PLUGIN = "dev.lull.nat.NativeMixinPlugin";

    public static void main(String[] args) {
        run();
    }

    public static void run() {
        // every group runs, so one run lists all that are missing
        StringBuilder failed = new StringBuilder();
        group("scene guard refusal", Wave1Checks::sceneGuardRefusal, failed);
        group("quad sort (H1)", QuadSortChecks::run, failed);
        group("platform gate", Wave1Checks::platformGate, failed);
        group("plugin decisions", Wave1Checks::pluginDecisions, failed);
        if (failed.length() > 0) throw new AssertionError("wave 1 checks failed:" + failed);
        System.out.println("wave 1 checks passed");
    }

    private static void group(String name, Runnable body, StringBuilder failed) {
        try {
            body.run();
        } catch (AssertionError e) {
            failed.append("\n  ").append(name).append(": ").append(e.getMessage());
        }
    }

    // ---- W1 -------------------------------------------------------------------------------------------------

    private static void sceneGuardRefusal() {
        check(refusal(1, 1) == null, "1 region, 1 command: valid scene");
        check(refusal(11, 286) == null, "the measured valid scene (11 regions, 286 commands)");
        check(refusal(Long.MAX_VALUE, Long.MAX_VALUE) == null, "huge counts are valid");

        String none = refusal(0, 0);
        check(none != null, "0 regions and 0 commands is refused");
        check(none.startsWith("scene invalid: "), "reason starts with 'scene invalid: ': " + none);
        check(none.contains("visible regions") && none.contains("draw commands"), "both causes named: " + none);

        String noRegions = refusal(0, 286);
        check(noRegions != null && noRegions.contains("visible regions") && !noRegions.contains("draw commands"),
                "only the region count named when only it is 0: " + noRegions);
        String noCommands = refusal(11, 0);
        check(noCommands != null && noCommands.contains("draw commands") && !noCommands.contains("visible regions"),
                "only the command count named when only it is 0: " + noCommands);

        String unknown = refusal(-1, -1);
        check(unknown != null && unknown.contains("unknown"), "a negative count means no reading: " + unknown);
        check(refusal(-1, 5) != null, "a missing region count is refused even with commands");
        check(refusal(5, -1) != null, "a missing command count is refused even with regions");

        for (String reason : new String[] {none, noRegions, noCommands, unknown}) {
            check(reason.indexOf('\n') < 0 && reason.indexOf('\r') < 0, "reason is one line: " + reason);
        }
    }

    // ---- W2 -------------------------------------------------------------------------------------------------

    private static void platformGate() {
        check(supported("Windows 11", "amd64"), "Windows 11 amd64");
        check(supported("Windows 10", "amd64"), "Windows 10 amd64");
        check(supported("Windows 11", "x86_64"), "Windows x86_64 spelling");
        check(supported("Windows Server 2022", "amd64"), "Windows Server amd64");
        check(!supported("Windows 11", "aarch64"), "Windows on ARM");
        check(!supported("Windows 11", "arm64"), "Windows on ARM, other spelling");
        check(!supported("Windows 11", "x86"), "32-bit Windows");
        check(!supported("Windows 11", "i386"), "32-bit Windows, other spelling");
        check(!supported("Linux", "amd64"), "Linux amd64");
        check(!supported("Linux", "x86_64"), "Linux x86_64");
        check(supported("Mac OS X", "x86_64"), "macOS Intel");
        check(supported("Mac OS X", "aarch64"), "macOS ARM");
        check(!supported("", ""), "empty strings");
        check(!supported("Windows 11", ""), "empty arch");
        check(!supported(null, "amd64"), "null OS name is false, not an exception");
        check(!supported("Windows 11", null), "null arch is false, not an exception");
        check(!supported(null, null), "null both");
    }

    /** every combination of the four inputs; the expected answer is written out by rule, not by the code under test */
    private static void pluginDecisions() {
        int combinations = 0;
        for (int bits = 0; bits < 16; bits++) {
            boolean switchedOn = (bits & 8) != 0;
            boolean supportedPlatform = (bits & 4) != 0;
            boolean libraryUsable = (bits & 2) != 0;
            boolean conflict = (bits & 1) != 0;
            String expected;
            if (!switchedOn) {
                expected = "SKIP";                 // switched off by the player: nothing installed, no exception
            } else if (!supportedPlatform || !libraryUsable) {
                expected = "STOP_NO_LIBRARY";      // no library for this system, or a broken one: stop with the reason
            } else if (conflict) {
                expected = "STOP_CONFLICT";
            } else {
                expected = "INSTALL";
            }
            String actual = decide(switchedOn, supportedPlatform, libraryUsable, conflict);
            check(expected.equals(actual), "decide(switchedOn=" + switchedOn + ", supported=" + supportedPlatform
                    + ", libraryUsable=" + libraryUsable + ", conflict=" + conflict + ") expected " + expected
                    + " but was " + actual);
            combinations++;
        }
        check(combinations == 16, "all 16 combinations ran");
        Class<?> decision = load(PLUGIN + "$Decision");
        check(decision.isEnum(), "Decision is an enum");
        java.util.Set<String> names = new java.util.TreeSet<>();
        for (Object constant : decision.getEnumConstants()) names.add(constant.toString());
        check(names.equals(java.util.Set.of("INSTALL", "SKIP", "STOP_NO_LIBRARY", "STOP_CONFLICT")),
                "Decision has exactly the four constants: " + names);
    }

    // ---- reflection helpers ----------------------------------------------------------------------------------

    private static String refusal(long regions, long commands) {
        return (String) call(GUARD, "refusal", new Class<?>[] {long.class, long.class}, regions, commands);
    }

    private static boolean supported(String osName, String osArch) {
        return (boolean) call(LOADER, "supportedPlatform", new Class<?>[] {String.class, String.class}, osName, osArch);
    }

    private static String decide(boolean switchedOn, boolean supportedPlatform, boolean libraryUsable, boolean conflict) {
        return String.valueOf(call(PLUGIN, "decide", new Class<?>[] {boolean.class, boolean.class, boolean.class,
                boolean.class}, switchedOn, supportedPlatform, libraryUsable, conflict));
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("missing class " + name, e);
        } catch (ExceptionInInitializerError | NoClassDefFoundError e) {
            throw new AssertionError("class " + name + " cannot initialise in a plain JVM (static initializer must be"
                    + " harmless, see the spec): " + e, e);
        }
    }

    private static Object call(String className, String method, Class<?>[] types, Object... args) {
        Class<?> type = load(className);
        Method found;
        try {
            found = type.getMethod(method, types);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("missing method " + className + "." + method + " with " + java.util.Arrays.toString(types), e);
        }
        if (!java.lang.reflect.Modifier.isStatic(found.getModifiers())) {
            throw new AssertionError(className + "." + method + " must be static");
        }
        try {
            return found.invoke(null, args);
        } catch (IllegalAccessException e) {
            throw new AssertionError(className + "." + method + " must be public", e);
        } catch (InvocationTargetException e) {
            throw new AssertionError(className + "." + method + " threw " + e.getCause(), e.getCause());
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
