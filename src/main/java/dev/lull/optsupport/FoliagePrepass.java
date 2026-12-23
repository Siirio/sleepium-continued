package dev.lull.optsupport;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Emberlens' depth pre-pass, turned to foliage. Emberlens draws the solid layer depth-only with an empty fragment
 * shader, so it stays off for every pack whose terrain shader discards (nearly all: leaves are cut out by alpha), and
 * it never draws the cut-out layer. Here the pre-pass draws the cut-out layer (leaves, plants) with a fragment that
 * drops every texel that is not fully opaque; the main pass keeps writing depth, so whatever the pre-pass leaves out is
 * drawn as before. The pack's own lighting then runs once per covered pixel instead of once per overlapping leaf.
 *
 * <p>Exact only while the pack keeps every opaque texel it draws there: allowed when each {@code discard} of its
 * cut-out shader compares an alpha (or is Complementary's far-away fading of snow layers, which are solid-layer blocks
 * and so never pre-drawn), no depth is written from the fragment shader. The pre-pass runs the cut-out layer's own vertex shader, so a pack
 * that gives the two layers different ones gets the positions of the layer drawn.
 */
public final class FoliagePrepass {
    private FoliagePrepass() {}

    private static final Pattern ALPHA_DISCARD = Pattern.compile(
            "if\\s*\\(\\s*(?:!\\s*\\(\\s*)?[A-Za-z_][\\w.\\[\\]]*\\.a\\s*(?:<=|>=|<|>)\\s*[\\w.\\-+]+\\s*\\)?\\s*\\)\\s*\\{?\\s*discard\\s*;");
    private static final Pattern SNOW_LAYER_FADE = Pattern.compile(
            "if\\s*\\(\\s*dither\\s*\\+\\s*[\\d.]+f?\\s*<\\s*snowFadeOut\\s*\\)\\s*\\{?\\s*discard\\s*;");
    private static final Pattern DISCARD = Pattern.compile("\\bdiscard\\b");
    private static final Pattern UV = Pattern.compile("_vert_tex_diffuse_coord\\s*=[^;=][^;]*;");
    private static final Pattern VERSION = Pattern.compile("#version[^\\n]*");

    /** why the pre-pass cannot be exact for these terrain sources, or null when it can */
    public static String refusal(String cutoutVertex, String cutoutFragment) {
        if (cutoutVertex == null || cutoutFragment == null) return "no terrain program";
        if (!cutoutVertex.contains("void _vert_init()") || !UV.matcher(cutoutVertex).find()) return "unknown vertex layout";
        if (cutoutFragment.contains("gl_FragDepth")) return "the fragment shader writes depth";
        int discards = 0, known = 0;
        for (Matcher m = DISCARD.matcher(cutoutFragment); m.find(); ) discards++;
        for (Matcher m = ALPHA_DISCARD.matcher(cutoutFragment); m.find(); ) known++;
        for (Matcher m = SNOW_LAYER_FADE.matcher(cutoutFragment); m.find(); ) known++;
        return discards == known ? null : (discards - known) + " discard(s) not by alpha";
    }

    /** the pack's terrain vertex shader, also handing on the texture coordinate */
    public static String vertex(String source) {
        String assigned = UV.matcher(source).replaceAll("$0 sleep_uv = _vert_tex_diffuse_coord;");
        int init = assigned.indexOf("void _vert_init()");
        return assigned.substring(0, init) + "out vec2 sleep_uv;\n" + assigned.substring(init);
    }

    /** keeps only fully opaque texels of the block atlas (texture unit 0, the sampler's default) */
    public static String fragment(String emptyFragment) {
        Matcher m = VERSION.matcher(emptyFragment);
        return (m.find() ? m.group() : "#version 330 core") + "\nuniform sampler2D sleep_atlas;\nin vec2 sleep_uv;\n"
                + "void main() {\n    if (texture(sleep_atlas, sleep_uv).a < 0.999) discard;\n}\n";
    }

    public static boolean decide(Object pipeline) {
        String why = refusal(source(pipeline, "getTerrainCutoutVertexShaderSource"), source(pipeline, "getTerrainCutoutFragmentShaderSource"));
        for (String stage : new String[] {"getTerrainSolidGeometryShaderSource", "getTerrainSolidTessControlShaderSource",
                "getTerrainSolidTessEvalShaderSource", "getTerrainCutoutGeometryShaderSource",
                "getTerrainCutoutTessControlShaderSource", "getTerrainCutoutTessEvalShaderSource"})
            if (source(pipeline, stage) != null) why = "geometry or tessellation stage";
        System.out.println("[sleep/opt] foliage depth pre-pass: " + (why == null ? "on" : "off, " + why));
        return why == null;
    }

    public static String source(Object pipeline, String getter) {
        try {
            Optional<?> o = (Optional<?>) MethodHandles.publicLookup()
                    .findVirtual(pipeline.getClass(), getter, MethodType.methodType(Optional.class)).invoke(pipeline);
            return (String) o.orElse(null);
        } catch (Throwable t) {
            throw new IllegalStateException("Emberlens terrain pipeline without " + getter, t);
        }
    }

    /** IrisChunkProgramOverrides.prepassActive; null without Emberlens */
    private static final VarHandle ACTIVE = activeFlag();

    private static VarHandle activeFlag() {
        try {
            Class<?> c = Class.forName("net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisChunkProgramOverrides",
                    false, FoliagePrepass.class.getClassLoader());
            return MethodHandles.publicLookup().findStaticVarHandle(c, "prepassActive", boolean.class);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static boolean drawing() {
        return ACTIVE != null && (boolean) ACTIVE.get();
    }
}
