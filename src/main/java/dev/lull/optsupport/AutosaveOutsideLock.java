package dev.lull.optsupport;

import net.minecraft.server.level.ChunkHolder;

/**
 * The check mode of AutosaveOutsideLockMixin ({@code -Dlab.verify.AutosaveOutsideLockMixin=true}): for every save it
 * moved, logs the chunk C2ME picked, the chunk saved, the thread, and whether C2ME's lock was still held at the save
 * (it must not be). A difference is counted and logged as MISMATCH.
 */
public final class AutosaveOutsideLock {
    private AutosaveOutsideLock() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.AutosaveOutsideLockMixin");

    private static long saves, mismatches, savedTrue;
    private static java.lang.reflect.Field dirty;
    private static boolean dirtySearched;
    private static Object picked;
    private static Thread pickThread;

    /** C2ME's dirty-chunk map of this ChunkMap (its own field: by name, else by type), or null */
    private static Object dirtyMap(Object chunkMap) {
        if (!dirtySearched) {
            dirtySearched = true;
            for (java.lang.reflect.Field f : chunkMap.getClass().getDeclaredFields())
                if (f.getType().getName().equals("it.unimi.dsi.fastutil.objects.Object2LongLinkedOpenHashMap")
                        && (dirty == null || f.getName().contains("AutoSave"))) {
                    f.setAccessible(true);
                    dirty = f;
                }
        }
        try {
            return dirty == null ? null : dirty.get(chunkMap);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    public static void before(Object chunkMap, ChunkHolder h) {
        picked = h.getPos();
        pickThread = Thread.currentThread();
        Object map = dirtyMap(chunkMap);
        boolean held = map != null && Thread.holdsLock(map);
        saves++;
        if (held || map == null) {
            mismatches++;
            System.out.println("[sleep/verify] AutosaveOutsideLockMixin MISMATCH: " + (map == null ? "C2ME's dirty map not found" : "the lock is still held at the save") + " (" + mismatches + ")");
        }
    }

    public static void after(ChunkHolder h, boolean saved) {
        if (saved) savedTrue++;
        boolean same = h.getPos().equals(picked) && Thread.currentThread() == pickThread;
        if (!same) {
            mismatches++;
            System.out.println("[sleep/verify] AutosaveOutsideLockMixin MISMATCH: picked " + picked + ", saved " + h.getPos() + " (" + mismatches + ")");
        }
        HotspotHooks.verifyLog("AutosaveOutsideLockMixin", "C2ME picked " + picked + ", saved outside its lock on " + Thread.currentThread().getName()
                + " (written: " + saved + "; saves " + saves + ", written " + savedTrue + ", mismatches " + mismatches + ")", saves);
    }
}
