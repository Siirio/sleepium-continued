package dev.lull.optsupport;

import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

/**
 * Whether a shader pack draws the game: Sleepium's own drawing stands aside then. Asked at each use, not cached: the
 * shader mod sets its pipeline up inside the first frame after a switch, and the call is a few field reads.
 */
public final class ShaderPack {
    /** the shader mod's IrisApi.isShaderPackInUse, or null without one; asked directly, so no renderer is needed */
    private static final MethodHandle IN_USE = irisApi("isShaderPackInUse");
    private static final boolean SHADER_MOD = IN_USE != null;
    private static final MethodHandle SHADOW_PASS = irisApi("isRenderingShadowPass");

    private ShaderPack() {}

    private static MethodHandle irisApi(String method) {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().unreflect(api.getMethod(method)).bindTo(instance);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static boolean on() {
        // one owner decides: the shader mod's answer where a shader mod is installed (the same question Embium asks), and
        // only without one Sleepium's own pack loader (which never runs beside a shader mod)
        return SHADER_MOD ? shaderModDraws() : dev.lull.shaders.ShaderPipeline.active;
    }

    private static boolean shaderModDraws() {
        return ask(IN_USE);
    }

    /** whether the shader mod is drawing its shadow map now; true only on the render thread */
    public static boolean shadowPass() {
        return RenderSystem.isOnRenderThread() && ask(SHADOW_PASS);
    }

    /**
     * the render cache draws live instead: in the shadow pass (the shadow skips parts of an entity - banner patterns,
     * glint, map, sign text - so what is recorded there is not the entity; and a recording of the main pass would add
     * those parts to the shadow), and off the render thread with a pack (its entity, block entity and item ids are
     * render-thread state). Everywhere else with a pack the cache records and replays with the ids kept per run of
     * vertices (VertexTags) and the vertices written through the pack's extended buffer (the per-vertex replay).
     */
    public static boolean cacheDrawsLive() {
        if (!(SHADER_MOD ? shaderModDraws() : dev.lull.shaders.ShaderPipeline.active)) return false;
        return !RenderSystem.isOnRenderThread() || ask(SHADOW_PASS);
    }

    private static boolean ask(MethodHandle question) {
        if (question == null) return false;
        try {
            return (boolean) question.invoke();
        } catch (Throwable e) {
            return false;
        }
    }
}
