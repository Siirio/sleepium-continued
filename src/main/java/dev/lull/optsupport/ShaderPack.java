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
        // the second: Sleepium's own pack loader, which runs only when no shader mod is installed
        return shaderModDraws() || dev.lull.shaders.ShaderPipeline.active;
    }

    private static boolean shaderModDraws() {
        return ask(IN_USE);
    }

    /** whether the shader mod is drawing its shadow map now; true only on the render thread */
    public static boolean shadowPass() {
        return RenderSystem.isOnRenderThread() && ask(SHADOW_PASS);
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
