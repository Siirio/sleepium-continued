package dev.lull.optsupport;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules over a shader pack's program as Emberlens transformed it, for work the driver cannot take out itself. A rule
 * matches what it was written for and returns the source as it is otherwise.
 *
 * <p>Complementary Unbound r5.10, {@code composite}: the reflection pass writes one image (colortex7: reflections and
 * the previous depth). Its only readers are this pass itself and composite1's reflection blend. With block reflections
 * below the PBR level and no world space reflections, the pass's own history read is compiled out (no colortex1 /
 * colortex7) and its condition is opaque surfaces only ({@code z0 == z1}); the same two settings compile composite1's
 * blend out. The image then has no reader, and the pass is left to discard every pixel: what is on screen is the same.
 * The pack's other uses of the name gaux4 are its own texture, bound in gbuffers and shadow only.
 */
public final class ExactGlsl {
    private static final String PACK = "ComplementaryUnbound_r5.10";

    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(?:void\\s*)?\\)\\s*\\{");
    private static final Pattern DECLARATION = Pattern.compile("\\buniform\\s+\\w+\\s+\\w+\\s*;");
    private static final Pattern HISTORY = Pattern.compile("\\b(?:colortex1|colortex7|gaux4)\\b");
    private static final Pattern OPAQUE_ONLY =
            Pattern.compile("\\bz0\\s*<\\s*1(?:\\.0*)?[fF]?\\s*&&\\s*z0\\s*==\\s*z1\\b");

    private ExactGlsl() {}

    /** The fragment source to compile for this composite program; {@code fragment} itself when no rule matches. */
    public static String composite(String pack, String program, String fragment) {
        if (pack == null || !pack.startsWith(PACK) || !"composite".equals(program) || fragment == null) return fragment;
        if (!fragment.contains("reflectOutput") || !OPAQUE_ONLY.matcher(fragment).find()) return fragment;
        if (HISTORY.matcher(DECLARATION.matcher(fragment).replaceAll("")).find()) return fragment;
        Matcher main = MAIN.matcher(fragment);
        if (!main.find()) return fragment;
        return fragment.substring(0, main.end()) + "\ndiscard;\n" + fragment.substring(main.end());
    }
}
