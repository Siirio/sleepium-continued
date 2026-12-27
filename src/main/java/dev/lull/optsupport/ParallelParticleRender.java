package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lab.runtime.LabRuntime;
import dev.lull.opt.BufferBuilderAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import org.lwjgl.system.MemoryUtil;

/**
 * -Dlab.particles.parallelRender=true: a particle list that does not go to the GPU records (under a shader pack) is
 * turned into vertices on the worker threads. Each particle whose render ParticlePurity proves safe is rendered into a
 * recorder of the thread that took it; the engine's own loop then appends its bytes in place of calling render, so the
 * order, the frustum test and every other particle are as before. A render that throws switches this off for the run.
 */
public final class ParallelParticleRender {
    private ParallelParticleRender() {}

    private static boolean on = Boolean.getBoolean("lab.particles.parallelRender");
    private static final int MIN = Integer.getInteger("lab.particles.renderMin", 128);
    private static final int CHUNK = 32;

    private static Particle[] items = new Particle[1024];
    /** per particle: the recorder that drew it, its first vertex and its count (-1: not drawn) */
    private static int[] by = new int[1024], first = new int[1024], count = new int[1024];
    private static final List<RecordingBuilder> RECORDERS = new ArrayList<>();
    private static final AtomicInteger NEXT = new AtomicInteger(), RUNNING = new AtomicInteger();
    private static volatile Throwable error;
    private static int size, cursor;
    private static boolean ran;
    private static BufferBuilder target;

    /** render thread, after the sheet's begin */
    public static void prepare(Collection<Particle> queue, BufferBuilder bb, Camera camera, float partialTick) {
        target = null;
        if (!on || queue == null || camera == null || queue.size() < MIN) return;
        BufferBuilderAccessor a = (BufferBuilderAccessor) bb;
        if (!a.sleep$building() || a.sleep$format() != DefaultVertexFormat.PARTICLE || a.sleep$mode() != VertexFormat.Mode.QUADS
                || a.sleep$elementIndex() != 0) return;
        if (items.length < queue.size()) {
            int n = Math.max(queue.size(), items.length * 2);
            items = new Particle[n];
            by = new int[n];
            first = new int[n];
            count = new int[n];
        }
        int n = 0;
        for (Particle p : queue)
            if (ParticlePurity.drawSafe(p.getClass())) items[n++] = p;
        if (n < MIN) {
            java.util.Arrays.fill(items, 0, n, null);
            return;
        }
        if (!ran) {
            ran = true;
            System.out.println("[sleep/opt] parallel particle drawing: first batch of " + n + " particles on the workers");
        }
        size = n;
        cursor = 0;
        LabRuntime pool = FrameReactor.pool();
        int helpers = Math.min(pool.workerCount(), (n - 1) / CHUNK);
        while (RECORDERS.size() <= helpers) RECORDERS.add(recorder());
        for (int i = 0; i <= helpers; i++) RECORDERS.get(i).reset();
        NEXT.set(0);
        RUNNING.set(helpers);
        error = null;
        for (int i = 1; i <= helpers; i++) {
            int r = i;
            pool.execute(() -> {
                try {
                    draw(r, camera, partialTick);
                } finally {
                    RUNNING.decrementAndGet();
                }
            });
        }
        draw(0, camera, partialTick);
        while (RUNNING.get() != 0) Thread.onSpinWait();
        if (error != null) {
            on = false;
            System.out.println("[sleep/opt] parallel particle drawing off, a particle failed on a worker: " + error);
            error.printStackTrace();
        }
        target = bb;
    }

    private static RecordingBuilder recorder() {
        // Embium's particle writer asks its builder to be a VertexBufferWriter
        RecordingBuilder r = EMBIUM ? new EmbiumRecordingBuilder(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
                : new RecordingBuilder(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS);
        r.deferTags = true;
        return r;
    }

    private static final boolean EMBIUM = ParallelParticleRender.class.getClassLoader()
            .getResource("me/jellysquid/mods/sodium/client/render/immediate/model/EntityRenderer.class") != null;

    private static void draw(int recorder, Camera camera, float partialTick) {
        RecordingBuilder rec = RECORDERS.get(recorder);
        for (int s; (s = NEXT.getAndAdd(CHUNK)) < size; ) {
            for (int i = s, e = Math.min(size, s + CHUNK); i < e; i++) {
                int from = rec.n;
                by[i] = recorder;
                first[i] = from;
                try {
                    items[i].render(rec, camera, partialTick);
                    count[i] = rec.n - from;
                } catch (Throwable t) {
                    error = t;
                    rec.rollback();
                    count[i] = -1;
                }
            }
        }
    }

    /** In place of particle.render: true if its vertices were recorded and are now in the builder. */
    public static boolean splice(Particle particle, VertexConsumer buffer) {
        if (target == null || buffer != target) return false;
        int i = cursor;
        while (i < size && items[i] != particle) i++;   // the loop skips what the frustum test dropped
        if (i == size) return false;
        cursor = i + 1;
        int vertices = count[i];
        if (vertices < 0) return false;
        BufferBuilderAccessor a = (BufferBuilderAccessor) target;
        int stride = DefaultVertexFormat.PARTICLE.getVertexSize(), bytes = vertices * stride;
        a.sleep$ensureCapacity(bytes + stride);
        int at = a.sleep$nextElementByte();
        MemoryUtil.memCopy(RECORDERS.get(by[i]).mem + (long) first[i] * stride, MemoryUtil.memAddress0(a.sleep$buffer()) + at, bytes);
        a.sleep$setVertices(a.sleep$vertices() + vertices);
        a.sleep$setNextElementByte(at + bytes);
        return true;
    }

    public static void done() {
        if (size > 0) java.util.Arrays.fill(items, 0, size, null);
        size = 0;
        target = null;
    }
}
