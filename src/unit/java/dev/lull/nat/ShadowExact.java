package dev.lull.nat;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.util.SplittableRandom;
import java.util.function.Consumer;
import me.jellysquid.mods.sodium.client.render.chunk.occlusion.GridWalkRef;
import org.joml.Vector4f;

final class ShadowExact {
    private ShadowExact() {}

    static void shape(SplittableRandom r, ByteBuffer frame) {
        frame.putInt(GridWalkRef.FLAGS_AT, frame.getInt(GridWalkRef.FLAGS_AT) | GridWalkRef.SHAPE);
        int boxes = r.nextInt(4);
        int count = r.nextInt(14);
        frame.putInt(GridWalkRef.BOXES_AT, boxes).putInt(GridWalkRef.PLANE_COUNT_AT, count);
        frame.putDouble(GridWalkRef.REJECT_AT, r.nextInt(20) == 0 ? Double.NEGATIVE_INFINITY : r.nextDouble(16, 700));
        frame.putDouble(GridWalkRef.ACCEPT_AT, r.nextDouble(0, 200));
        for (int i = 0; i < count; i++) {
            float[] plane = plane(r);
            for (int k = 0; k < 4; k++) frame.putFloat(GridWalkRef.SHAPE_PLANES_AT + 16 * i + 4 * k, plane[k]);
        }
    }

    private static float[] plane(SplittableRandom r) {
        float[] p = {(float) r.nextDouble(-1, 1), (float) r.nextDouble(-1, 1), (float) r.nextDouble(-1, 1),
                (float) r.nextDouble(20, 500)};
        if (r.nextInt(30) == 0) p[r.nextInt(3)] = r.nextBoolean() ? Float.NaN : -0.0f;
        return p;
    }

    static void frustum(SplittableRandom r, File jar, Consumer<String> fail) throws Exception {
        if (!jar.isFile()) {
            System.out.println("shadow frustum formula: SKIPPED, no " + jar);
            return;
        }
        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar.toURI().toURL()},
                ShadowExact.class.getClassLoader())) {
            Class<?> type = loader.loadClass("net.irisshaders.iris.shadows.frustum.advanced.AdvancedShadowCullingFrustum");
            Class<?> culler = loader.loadClass("net.irisshaders.iris.shadows.frustum.BoxCuller");
            Field unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
            unsafe.setAccessible(true);
            Object frustum = ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type);
            Vector4f[] planes = new Vector4f[13];
            set(type, frustum, "planes", planes);
            Method corners = type.getDeclaredMethod("checkCornerVisibility", float.class, float.class, float.class,
                    float.class, float.class, float.class);
            corners.setAccessible(true);
            Method culled = culler.getMethod("isCulledSodium", double.class, double.class, double.class,
                    double.class, double.class, double.class);
            int checked = 0;
            for (int round = 0; round < 200_000; round++) {
                float[] p = plane(r);
                planes[0] = new Vector4f(p[0], p[1], p[2], p[3]);
                set(type, frustum, "planeCount", 1);
                float x = (float) r.nextDouble(-600, 600), y = (float) r.nextDouble(-600, 600);
                float z = (float) r.nextDouble(-600, 600), s = 9.125f;
                float a = x - s, b = y - s, c = z - s, d = x + s, e = y + s, f = z + s;
                if (round % 2 == 0) {
                    p[3] = -(p[0] * (p[0] < 0 ? a : d) + (p[1] * (p[1] < 0 ? b : e) + p[2] * (p[2] < 0 ? c : f)));
                    planes[0].w = p[3];
                }
                boolean real = (int) corners.invoke(frustum, a, b, c, d, e, f) > 0;
                boolean ours = !(p[0] * (p[0] < 0 ? a : d) + (p[1] * (p[1] < 0 ? b : e) + p[2] * (p[2] < 0 ? c : f))
                        < -p[3]);
                double distance = r.nextDouble(16, 600);
                Object box = culler.getConstructor(double.class).newInstance(distance);
                boolean realCull = (boolean) culled.invoke(box, a, b, c, d, e, f);
                boolean ourCull = d < -distance || a > distance || e < -distance || b > distance
                        || f < -distance || c > distance;
                if (real != ours || realCull != ourCull) {
                    fail.accept("shadow frustum formula differs, round " + round);
                    return;
                }
                checked++;
            }
            System.out.println("shadow frustum formula equal to Emberlens's own: " + checked + " boxes");
        }
    }

    private static void set(Class<?> type, Object target, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
