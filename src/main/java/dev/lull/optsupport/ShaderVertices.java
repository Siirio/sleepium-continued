package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lull.opt.BufferBuilderAccessor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

/**
 * RenderCache with a shader pack: the builder's format is the shader mod's 56-byte entity format, so a recording (36-byte
 * NEW_ENTITY vertices) cannot be copied as it is and went back through seven VertexConsumer calls and the mod's endVertex
 * per vertex. Here the same bytes are written straight into the builder: the posed position, the recording's colour, UV,
 * overlay and light, the three ids; then the shader mod's own quad finisher (iris$finishEntityPolygon) computes mid UV,
 * face normal and tangent from those four vertices, as it does after the fourth endVertex. The recorded normal is not
 * transformed: the finisher overwrites all four from the positions. Quads only (a triangle keeps the normal it was given).
 *
 * <p>-Dlab.rcache.shaderBulk=false: the per-vertex way. -Dlab.rcache.verify=true: both, compared byte for byte.
 */
final class ShaderVertices {
    static final int STRIDE = 56;
    private static final int SOURCE_STRIDE = 36;
    static long vertices;

    private static final Class<?> EXTENDED;
    private static final Object FORMAT;
    private static final MethodHandle POLYGON_SIZE, PENDING, FINISH;

    static {
        Class<?> extended = null;
        Object format = null;
        MethodHandle size = null, pending = null, finish = null;
        if (VertexTags.ON && !"false".equals(System.getProperty("lab.rcache.shaderBulk"))) {
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.vertices.IrisExtendedBufferBuilder");
                MethodHandles.Lookup l = MethodHandles.publicLookup();
                MethodType count = MethodType.methodType(int.class);
                size = l.findVirtual(c, "iris$entityPolygonSize", count).asType(MethodType.methodType(int.class, Object.class));
                pending = l.findVirtual(c, "iris$vertexCount", count).asType(MethodType.methodType(int.class, Object.class));
                finish = l.findVirtual(c, "iris$finishEntityPolygon", MethodType.methodType(void.class, int.class))
                        .asType(MethodType.methodType(void.class, Object.class, int.class));
                format = Class.forName("net.irisshaders.iris.vertices.IrisVertexFormats").getField("ENTITY").get(null);
                if (((VertexFormat) format).getVertexSize() == STRIDE) extended = c;
            } catch (ReflectiveOperationException e) {
                System.out.println("[sleep/opt] render cache: no bulk replay with a shader pack, this shader mod has no quad finisher (" + e + ")");
            }
        }
        EXTENDED = extended;
        FORMAT = format;
        POLYGON_SIZE = size;
        PENDING = pending;
        FINISH = finish;
    }

    private ShaderVertices() {}

    /**
     * Appends one recorded segment to a builder of the shader mod's entity format; false (nothing written) for any other
     * builder or segment. now: scratch for the ids of the current run.
     */
    static boolean append(BufferBuilder bb, long src, int n, VertexFormat recorded, VertexFormat.Mode mode, Matrix4f m,
                          int[] runAt, int[] runTag, int run, int runs, int[] now) {
        if (EXTENDED == null || recorded != DefaultVertexFormat.NEW_ENTITY || mode != VertexFormat.Mode.QUADS || n % 4 != 0 || !EXTENDED.isInstance(bb)) return false;
        BufferBuilderAccessor a = (BufferBuilderAccessor) bb;
        if (!a.sleep$building() || a.sleep$format() != FORMAT || a.sleep$mode() != mode || a.sleep$elementIndex() != 0) return false;
        try {
            if ((int) POLYGON_SIZE.invokeExact((Object) bb) != 4 || (int) PENDING.invokeExact((Object) bb) != 0) return false;
            a.sleep$ensureCapacity((n + 1) * STRIDE);   // room for one more vertex after them, as endVertex keeps it
            int at = a.sleep$nextElementByte(), count = a.sleep$vertices();
            long base = MemoryUtil.memAddress0(a.sleep$buffer());
            VertexTags.read(now, 0);
            int end = run + runs;
            for (int i = 0; i < n; i++) {
                if (run < end && runAt[run] == i) {
                    VertexTags.write(runTag, 3 * run);   // the state the per-vertex way leaves behind
                    System.arraycopy(runTag, 3 * run++, now, 0, 3);
                }
                long v = src + (long) i * SOURCE_STRIDE, d = base + at;
                float x = MemoryUtil.memGetFloat(v), y = MemoryUtil.memGetFloat(v + 4), z = MemoryUtil.memGetFloat(v + 8);
                MemoryUtil.memPutFloat(d, m.m00() * x + m.m10() * y + m.m20() * z + m.m30());
                MemoryUtil.memPutFloat(d + 4, m.m01() * x + m.m11() * y + m.m21() * z + m.m31());
                MemoryUtil.memPutFloat(d + 8, m.m02() * x + m.m12() * y + m.m22() * z + m.m32());
                MemoryUtil.memCopy(v + 12, d + 12, 20);   // colour, UV, overlay, light: the same offsets in both formats
                MemoryUtil.memPutShort(d + 36, (short) now[0]);
                MemoryUtil.memPutShort(d + 38, (short) now[1]);
                MemoryUtil.memPutShort(d + 40, (short) now[2]);
                at += STRIDE;
                if ((i & 3) == 3) {
                    a.sleep$setNextElementByte(at);
                    a.sleep$setVertices(count + i + 1);
                    FINISH.invokeExact((Object) bb, at);
                }
            }
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
        vertices += n;
        return true;
    }
}
