package dev.lull.nat;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Larion Forge Port's density function types ({@code larionforgeport:signum, div, sqrt, sine, x, z}). The mod is not a
 * dependency, so its classes are known by name, and only the exact classes of the version whose maths was read: a class
 * counts only when the SHA-256 of its class file is the one recorded here (larionforgeport-0.7-all.jar). Its record
 * accessors are read by reflection, once per class.
 *
 * <p>The maths, from that version's class files: signum is {@code Math.signum}, sqrt is 0 where the input is not above 0
 * and {@code Math.sqrt} above it, div is 0 where the divisor is exactly 0 and the quotient else, x and z are the
 * block's coordinate clamped to plus and minus 3.0E7 (they read no y), sine is {@code Math.sin} (not ported: HotSpot's
 * intrinsic may differ from any other sine in the last bit; a sine over a y-reading input stays Java).
 */
final class LarionOps {
    enum Kind { SIGNUM, DIV, SQRT, SINE, X, Z }

    private static final String PREFIX = "com.misanthropy.linggango.larionforgeport.density_function_types.";
    /** SHA-256 of the class files of larionforgeport-0.7-all.jar */
    private static final Map<String, String> HASHES = Map.of(
            "Signum", "5f553e4aba2a6520c337118f50afbb81b59be94d77bcdf735f881546d80bae59",
            "Division", "9edd30a15316b866b8a4707071f28f18386ddb0c279982957b65c315eb440551",
            "Sqrt", "be5cccbbb2605a8ef84681dd744bced5eccd2bae28adffe3d373d58b16c06ba9",
            "Sine", "c0b10ba1eaf483bb7b1c020d06bb6e7522afca74cec97b30bd7c24e0438d2075",
            "XCoord", "cf978b032e05f4a72cd624157a1ef7ea84a2aa8914f1535a81e6bcf387acc05c",
            "ZCoord", "9a1cb97063ce9d0fd806a26b71fb6b9eb56ee89739f762a403dbb38dca2dcb48");
    private static final Map<String, Kind> KINDS = Map.of("Signum", Kind.SIGNUM, "Division", Kind.DIV, "Sqrt", Kind.SQRT,
            "Sine", Kind.SINE, "XCoord", Kind.X, "ZCoord", Kind.Z);

    /** What a class is and how to read its arguments. */
    private record Shape(Kind kind, Method first, Method second) {}

    private static final ClassValue<Shape> SHAPES = new ClassValue<>() {
        @Override
        protected Shape computeValue(Class<?> type) {
            String name = type.getName();
            if (!name.startsWith(PREFIX)) return null;
            String simple = name.substring(PREFIX.length());
            Kind kind = KINDS.get(simple);
            if (kind == null) return null;
            try {
                return switch (kind) {
                    case SIGNUM, SINE -> new Shape(kind, type.getMethod("input"), null);
                    case SQRT -> new Shape(kind, type.getMethod("df"), null);
                    case DIV -> new Shape(kind, type.getMethod("argument1"), type.getMethod("argument2"));
                    case X, Z -> new Shape(kind, null, null);
                };
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
    };

    private LarionOps() {}

    /** The kind of a Larion density function node, or null for any other class. Not yet checked against the recorded hash. */
    static Kind kind(Class<?> type) {
        Shape shape = SHAPES.get(type);
        return shape == null ? null : shape.kind;
    }

    /** Whether the class file is the version whose maths this file records. */
    static boolean verified(Class<?> type) {
        String name = type.getName();
        if (!name.startsWith(PREFIX)) return false;
        String expected = HASHES.get(name.substring(PREFIX.length()));
        if (expected == null || type.getClassLoader() == null) return false;
        try (InputStream in = type.getClassLoader().getResourceAsStream(name.replace('.', '/') + ".class")) {
            return in != null && matches(name.substring(PREFIX.length()), in.readAllBytes());
        } catch (IOException e) {
            return false;
        }
    }

    /** Whether {@code bytes} are the class file recorded for the class {@code simpleName} (Signum, Division, Sqrt, Sine, XCoord, ZCoord). */
    static boolean matches(String simpleName, byte[] bytes) {
        String expected = HASHES.get(simpleName);
        try {
            return expected != null
                    && HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(expected);
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }

    /** The first (or only) argument of a node {@link #kind} knows; x and z have none. */
    static DensityFunction first(DensityFunction node) {
        return argument(SHAPES.get(node.getClass()).first, node);
    }

    /** The second argument of a division. */
    static DensityFunction second(DensityFunction node) {
        return argument(SHAPES.get(node.getClass()).second, node);
    }

    private static DensityFunction argument(Method accessor, DensityFunction node) {
        try {
            return (DensityFunction) accessor.invoke(node);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot read an argument of " + node.getClass().getName(), e);
        }
    }
}
