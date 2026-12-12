package dev.lull.merged.hudbatch;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    private static Field renderingLevel, extended;
    private static Method beginPlain;
    private static boolean installed, usable = true;

    static {
        var mods = LoadingModList.get();
        installed = mods != null && mods.getModFileById("oculus") != null;
        if (installed) {
            usable = false;
            for (String pack : new String[] {"net.coderbot.iris.vertices", "net.irisshaders.iris.vertices"}) {
                try {
                    Class<?> state = Class.forName(pack + ".ImmediateState");
                    renderingLevel = state.getField("isRenderingLevel");
                    extended = state.getField("renderWithExtendedVertexFormat");
                    beginPlain = Class.forName(pack + ".ExtendingBufferBuilder").getMethod("iris$beginWithoutExtending",
                            VertexFormat.Mode.class, VertexFormat.class);
                    usable = true;
                    break;
                } catch (ReflectiveOperationException | LinkageError e) {
                    LOG.debug("not in {}", pack, e);
                }
            }
            if (!usable) LOG.warn("the shader mod's buffer classes were not found: the screen elements are drawn unbatched");
        }
    }

    public static boolean usable() {
        return usable;
    }

    private static boolean outsideWorld() throws IllegalAccessException {
        return installed && usable && !renderingLevel.getBoolean(null);
    }

    static boolean beginPlain(BufferBuilder builder, RenderType type) {
        try {
            if (!outsideWorld()) return false;
            beginPlain.invoke(builder, type.mode(), type.format());
            return true;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void extendedFormat(boolean on) {
        try {
            if (outsideWorld()) extended.setBoolean(null, on);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
