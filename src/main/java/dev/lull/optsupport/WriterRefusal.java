package dev.lull.optsupport;

import me.jellysquid.mods.sodium.client.render.vertex.VertexConsumerUtils;

/**
 * HoldModelPartWriterMixin's two calls into the renderer's VertexConsumerUtils, made only when the installed renderer has
 * them: the in-repo embium fork does, Emberbium's published build does not (a call there is a NoSuchMethodError at the
 * first entity drawn without a shader pack). Without them the renderer's fast part writer simply keeps every part.
 */
public final class WriterRefusal {
    private static final boolean PRESENT = probe();

    private WriterRefusal() {}

    private static boolean probe() {
        try {
            Class<?> c = Class.forName("me.jellysquid.mods.sodium.client.render.vertex.VertexConsumerUtils");
            c.getMethod("refuseNextConversion");
            c.getMethod("dropRefusal");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    public static void refuseNext() {
        if (PRESENT) VertexConsumerUtils.refuseNextConversion();
    }

    public static void drop() {
        if (PRESENT) VertexConsumerUtils.dropRefusal();
    }
}
