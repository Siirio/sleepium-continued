package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.VertexFormat;

/**
 * -Dlab.prender.bulkWriter=true (next to Embium): the recorders of the worker jobs take Embium's bulk model writes
 * instead of one call a vertex. Only with an Embium whose model writer works in per-thread memory (its
 * EntityRenderer.THREAD_SAFE); an older one shares that memory between threads, so the recorders stay plain.
 */
public final class BulkWriter {
    private static final boolean ON = Boolean.getBoolean("lab.prender.bulkWriter") && embiumThreadSafe();

    private BulkWriter() {}

    static RecordingBuilder recorder(VertexFormat format, VertexFormat.Mode mode) {
        // EmbiumRecordingBuilder names Embium's classes: it is loaded only here, when Embium is there
        return ON ? new EmbiumRecordingBuilder(format, mode) : new RecordingBuilder(format, mode);
    }

    private static boolean embiumThreadSafe() {
        try {
            Class<?> writer = Class.forName("me.jellysquid.mods.sodium.client.render.immediate.model.EntityRenderer", false, BulkWriter.class.getClassLoader());
            writer.getField("THREAD_SAFE");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (NoSuchFieldException e) {
            System.out.println("[sleep/opt] parallel render: this Embium writes models through memory shared by all threads, the bulk writer stays off");
            return false;
        }
    }
}
