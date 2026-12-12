package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.opt.BufferBuilderAccessor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/**
 * ReLibPairedFastMixin's work: Re-Lib's own flush run once per non-empty half of a PairedVertexConsumer (often only
 * one half is set), with the context's consumer set to that half (its bulk path), the batch restored between runs. Re-Lib's classes are reached by
 * their names (its jar is not on the compile path). Check mode ({@code -Dlab.verify.ReLibPairedFastMixin=true}): the
 * bulk bytes are written, copied, taken back, and Re-Lib's original per-vertex path then writes the batch; the two byte
 * ranges of each buffer are compared (a difference is a MISMATCH) and the original's bytes stay.
 */
public final class ReLibPairedFast {
    private ReLibPairedFast() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.ReLibPairedFastMixin");

    private static volatile boolean ready, broken;
    private static VarHandle CTX_CONSUMER, SIZE, PACKER, FIRST, SECOND;
    private static MethodHandle FLUSH;
    private static Class<?> PAIRED;

    /** the batcher thread's state: inside our own flush calls; the check mode's pending bulk bytes */
    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private static final class State {
        boolean inner;
        BufferBuilder[] halves;
        int[] starts;
        byte[][] bulk;
    }

    public static long batches, checks, mismatches;

    private static boolean init(Object batcher, Object ctx) {
        if (ready) return true;
        if (broken) return false;
        synchronized (ReLibPairedFast.class) {
            if (ready) return true;
            try {
                Class<?> bc = batcher.getClass(), cc = ctx.getClass();
                while (bc != null && !bc.getName().endsWith(".QueuedModelVertexBatcher")) bc = bc.getSuperclass();
                while (cc != null && !cc.getName().endsWith(".ModelRenderContext")) cc = cc.getSuperclass();
                if (bc == null || cc == null) throw new IllegalStateException("not Re-Lib's batcher / context: " + batcher.getClass() + ", " + ctx.getClass());
                MethodHandles.Lookup lb = MethodHandles.privateLookupIn(bc, MethodHandles.lookup()), lc = MethodHandles.privateLookupIn(cc, MethodHandles.lookup());
                Class<?> packer = Class.forName("com.astemir.astemirlib.re.client.model.render.pipeline.VertexPacker", false, bc.getClassLoader());
                PAIRED = Class.forName("com.astemir.astemirlib.re.client.shader.post.buffer.PostBufferSource$PairedVertexConsumer", false, bc.getClassLoader());
                MethodHandles.Lookup lp = MethodHandles.privateLookupIn(PAIRED, MethodHandles.lookup());
                CTX_CONSUMER = lc.findVarHandle(cc, "vertexConsumer", VertexConsumer.class);
                SIZE = lb.findVarHandle(bc, "bufferSize", int.class);
                PACKER = lb.findVarHandle(bc, "currentPacker", packer);
                FIRST = lp.findVarHandle(PAIRED, "first", VertexConsumer.class);
                SECOND = lp.findVarHandle(PAIRED, "second", VertexConsumer.class);
                FLUSH = lb.findVirtual(bc, "flush", java.lang.invoke.MethodType.methodType(void.class, cc));
                ready = true;
                return true;
            } catch (Throwable t) {
                broken = true;
                System.out.println("[sleep/opt] ReLibPairedFastMixin off: Re-Lib's batcher is not as expected (" + t + "); its flush runs as before");
                return false;
            }
        }
    }

    private static boolean bulkFormat(BufferBuilder b) {
        return ((BufferBuilderAccessor) b).sleep$format() == DefaultVertexFormat.NEW_ENTITY && ((BufferBuilderAccessor) b).sleep$elementIndex() == 0;
    }

    /** a half of the pair: null (Re-Lib skips it), or a BufferBuilder the bulk path can write; anything else stops the bulk path */
    private static boolean usable(Object h) {
        return h == null || h instanceof BufferBuilder b && bulkFormat(b);
    }

    /**
     * true when the batch was written here (Re-Lib's flush is then cancelled). The pair forwards each call to its first
     * half, then to its second, skipping a null half; here each non-null half gets the whole batch through Re-Lib's own
     * bulk path, first then second. Each buffer ends with the same bytes, since the two halves are different buffers.
     */
    public static boolean flush(Object batcher, Object ctx) {
        if (!init(batcher, ctx)) return false;
        State st = STATE.get();
        if (st.inner) return false;
        Object c = CTX_CONSUMER.get(ctx);
        if (VERIFY) seen(c);
        if (c == null || c.getClass() != PAIRED) return false;
        Object first = FIRST.get(c), second = SECOND.get(c);
        if (!usable(first) || !usable(second) || first == second) return false;   // (both null, or the same buffer twice)
        BufferBuilder[] halves = first == null ? new BufferBuilder[] {(BufferBuilder) second}
                : second == null ? new BufferBuilder[] {(BufferBuilder) first} : new BufferBuilder[] {(BufferBuilder) first, (BufferBuilder) second};
        int size = (int) SIZE.get(batcher);
        Object packer = PACKER.get(batcher);
        if (size == 0 || packer == null) return false;
        int[] starts = new int[halves.length], verts = new int[halves.length];
        for (int i = 0; i < halves.length; i++) {
            starts[i] = ((BufferBuilderAccessor) halves[i]).sleep$nextElementByte();
            verts[i] = ((BufferBuilderAccessor) halves[i]).sleep$vertices();
        }
        st.inner = true;
        try {
            for (int i = 0; i < halves.length; i++) {
                if (i > 0) {   // the batch again for the next half
                    SIZE.set(batcher, size);
                    PACKER.set(batcher, packer);
                }
                CTX_CONSUMER.set(ctx, halves[i]);
                FLUSH.invoke(batcher, ctx);
            }
        } catch (Throwable t) {
            throw new RuntimeException("ReLibPairedFastMixin: Re-Lib's flush", t);
        } finally {
            CTX_CONSUMER.set(ctx, c);
            st.inner = false;
        }
        batches++;
        if (!VERIFY) return true;
        // check mode: keep the bulk bytes, take them back, let the original path write the batch
        st.halves = halves;
        st.starts = starts;
        st.bulk = new byte[halves.length][];
        for (int i = 0; i < halves.length; i++) {
            st.bulk[i] = bytes(halves[i], starts[i]);
            ((BufferBuilderAccessor) halves[i]).sleep$setNextElementByte(starts[i]);
            ((BufferBuilderAccessor) halves[i]).sleep$setVertices(verts[i]);
        }
        SIZE.set(batcher, size);
        PACKER.set(batcher, packer);
        return false;
    }

    /** check mode: why batches take or skip the bulk path (consumer kind; for pairs, the halves' kinds and formats) */
    private static final java.util.Map<String, Long> SEEN = new java.util.concurrent.ConcurrentHashMap<>();
    private static long seenCount;

    private static void seen(Object c) {
        String k;
        if (c == null) k = "no consumer";
        else if (c.getClass() != PAIRED) k = c.getClass().getSimpleName();
        else k = "pair of " + half(FIRST.get(c)) + " + " + half(SECOND.get(c));
        SEEN.merge(k, 1L, Long::sum);
        seenCount++;
        HotspotHooks.verifyLog("ReLibPairedFastMixin (kinds)", "batches flushed " + seenCount + " by consumer " + SEEN, seenCount);
    }

    private static String half(Object h) {
        if (!(h instanceof BufferBuilder bb)) return h == null ? "null" : h.getClass().getSimpleName();
        return "BufferBuilder(" + (((BufferBuilderAccessor) bb).sleep$format() == DefaultVertexFormat.NEW_ENTITY ? "entity format" : "other format") + ")";
    }

    private static byte[] bytes(BufferBuilder bb, int from) {
        int to = ((BufferBuilderAccessor) bb).sleep$nextElementByte();
        java.nio.ByteBuffer buf = ((BufferBuilderAccessor) bb).sleep$buffer();
        byte[] out = new byte[Math.max(0, to - from)];
        for (int i = 0; i < out.length; i++) out[i] = buf.get(from + i);
        return out;
    }

    /** check mode, at the end of the original flush: its bytes against the bulk bytes */
    public static void compare() {
        State st = STATE.get();
        if (st.inner || st.bulk == null) return;
        checks++;
        StringBuilder sizes = new StringBuilder(), wrong = new StringBuilder();
        for (int i = 0; i < st.halves.length; i++) {
            byte[] orig = bytes(st.halves[i], st.starts[i]);
            int d = diff(st.bulk[i], orig);
            sizes.append(i == 0 ? "" : "+").append(orig.length);
            if (d >= 0) wrong.append(" buffer ").append(i + 1).append(" differs at byte ").append(d).append(" of ").append(orig.length).append('/').append(st.bulk[i].length);
        }
        if (wrong.length() > 0) {
            mismatches++;
            System.out.println("[sleep/verify] ReLibPairedFastMixin MISMATCH:" + wrong + " (" + mismatches + ")");
        }
        HotspotHooks.verifyLog("ReLibPairedFastMixin", "paired batches compared " + checks + " (last " + sizes + " bytes), mismatches " + mismatches, checks);
        st.halves = null;
        st.starts = null;
        st.bulk = null;
    }

    private static int diff(byte[] x, byte[] y) {
        if (x.length != y.length) return Math.min(x.length, y.length);
        for (int i = 0; i < x.length; i++) if (x[i] != y[i]) return i;
        return -1;
    }
}
