package dev.lull.optsupport;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * WhitecapColumnMemoMixin's one-frame memory of "not loaded" (null) and "dark" (Whitecap's NOT_LIT) column answers. Only
 * on the thread inside TileStore.onFrame, only during it. Dark answers are neither kept nor served while Sleepium's
 * client light job runs (it may light a section meanwhile). Check mode ({@code -Dlab.verify.WhitecapColumnMemoMixin=true}):
 * a remembered answer is not served; Whitecap scans as before and the fresh answer is compared with the remembered one.
 */
public final class WhitecapColumnMemo {
    private WhitecapColumnMemo() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.WhitecapColumnMemoMixin");

    /** the value standing for a remembered null */
    private static final Object MISSING = new Object();

    private static final Long2ObjectOpenHashMap<Object> MEMO = new Long2ObjectOpenHashMap<>();
    private static Thread owner;
    private static Object notLit;
    private static boolean notLitSearched;
    /** check mode: the remembered answer of the call in progress (MISSING-encoded), or null when none */
    private static Object expected;

    public static long served, kept, checks, mismatches;

    /** Whitecap's ColumnChunk.NOT_LIT (by reflection: Whitecap's class), or null */
    private static Object notLit(Object anyColumn) {
        if (!notLitSearched && anyColumn != null) {
            notLitSearched = true;
            try {
                notLit = anyColumn.getClass().getField("NOT_LIT").get(null);
            } catch (ReflectiveOperationException e) {
                System.out.println("[sleep/opt] WhitecapColumnMemoMixin: ColumnChunk.NOT_LIT not found (" + e + "): only missing chunks are remembered");
            }
        }
        return notLit;
    }

    public static void begin() {
        MEMO.clear();
        owner = Thread.currentThread();
    }

    public static void end() {
        MEMO.clear();
        owner = null;
    }

    private static boolean lightJob() {
        return ClientLightAsync.running();
    }

    public static void head(int cx, int cz, CallbackInfoReturnable<Object> cir) {
        expected = null;
        if (owner != Thread.currentThread()) return;
        Object v = MEMO.get(ChunkPos.asLong(cx, cz));
        if (v == null) return;
        if (v != MISSING && lightJob()) {   // a dark answer while the light job runs: ask again
            MEMO.remove(ChunkPos.asLong(cx, cz));
            return;
        }
        if (VERIFY) {
            expected = v;
            return;
        }
        served++;
        cir.setReturnValue(v == MISSING ? null : v);
    }

    public static void ret(int cx, int cz, Object result) {
        if (owner != Thread.currentThread()) return;
        if (expected != null) {
            checks++;
            Object now = result == null ? MISSING : result;
            if (now != expected) {
                mismatches++;
                System.out.println("[sleep/verify] WhitecapColumnMemoMixin MISMATCH: chunk " + cx + "," + cz + " remembered " + (expected == MISSING ? "missing" : "dark")
                        + ", now " + (result == null ? "missing" : result == notLit ? "dark" : "scanned") + " (" + mismatches + ")");
            }
            HotspotHooks.verifyLog("WhitecapColumnMemoMixin", "remembered answers checked " + checks + ", kept " + kept + ", mismatches " + mismatches, checks);
            expected = null;
        }
        if (result == null) {
            if (MEMO.put(ChunkPos.asLong(cx, cz), MISSING) == null) kept++;
        } else if (result == notLit(result) && !lightJob()) {
            if (MEMO.put(ChunkPos.asLong(cx, cz), result) == null) kept++;
        }
    }
}
