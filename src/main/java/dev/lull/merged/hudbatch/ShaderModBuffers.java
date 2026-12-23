package dev.lull.merged.hudbatch;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.fml.loading.LoadingModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * With Oculus (Iris) installed, vertices written outside the world must not get its extended format. After
 * ImmediatelyFast's IrisCompat (RaphiMC, LGPL-3.0-or-later); when its classes are not found, nothing is batched.
 */
public final class ShaderModBuffers {
    private static final Logger LOG = LoggerFactory.getLogger("Sleepium HUD batching");
    private static final boolean INSTALLED = shaderModInstalled();

    private static final Hooks HOOKS = INSTALLED ? link() : null;

    private static boolean shaderModInstalled() {
        var mods = LoadingModList.get();
        return mods != null && mods.getModFileById("oculus") != null;
    }

    private record Hooks(MethodHandle renderingLevel, MethodHandle extended, MethodHandle beginPlain) {}

    // Adapt the receiver once. A HUD batch then needs neither a reflective argument array nor a format lookup by name.
    private static Hooks link() {
        var lookup = MethodHandles.lookup();
        var begin = MethodType.methodType(void.class, VertexFormat.Mode.class, VertexFormat.class);
        for (String pack : new String[] {"net.coderbot.iris.vertices", "net.irisshaders.iris.vertices"}) {
            try {
                Class<?> state = Class.forName(pack + ".ImmediateState");
                Class<?> extension = Class.forName(pack + ".ExtendingBufferBuilder");
                return new Hooks(lookup.findStaticGetter(state, "isRenderingLevel", boolean.class),
                        lookup.findStaticSetter(state, "renderWithExtendedVertexFormat", boolean.class),
                        lookup.findVirtual(extension, "iris$beginWithoutExtending", begin)
                                .asType(begin.insertParameterTypes(0, BufferBuilder.class)));
            } catch (ReflectiveOperationException | LinkageError e) {
                LOG.debug("not in {}", pack, e);
            }
        }
        LOG.warn("the shader mod's buffer classes were not found: the screen elements are drawn unbatched");
        return null;
    }

    public static boolean usable() {
        return !INSTALLED || HOOKS != null;
    }

    private static boolean outsideWorld() throws Throwable {
        return HOOKS != null && !(boolean) HOOKS.renderingLevel.invokeExact();
    }

    static boolean beginPlain(BufferBuilder builder, RenderType type) {
        try {
            if (!outsideWorld()) return false;
            HOOKS.beginPlain.invokeExact(builder, type.mode(), type.format());
            return true;
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    static void extendedFormat(boolean on) {
        try {
            if (outsideWorld()) HOOKS.extended.invokeExact(on);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
