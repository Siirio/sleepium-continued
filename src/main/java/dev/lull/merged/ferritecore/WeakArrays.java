package dev.lull.merged.ferritecore;

import it.unimi.dsi.fastutil.HashCommon;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Arrays;

/**
 * One int array per content, held only as long as something else uses it: for the quads of models baked while playing,
 * which may be dropped and baked again (ModernFix). Not thread-safe; the caller locks.
 */
final class WeakArrays {
    private static final class Entry extends WeakReference<int[]> {
        private final int hash;
        private Entry next;

        private Entry(int[] data, int hash, Entry next, ReferenceQueue<int[]> dead) {
            super(data, dead);
            this.hash = hash;
            this.next = next;
        }
    }

    private final ReferenceQueue<int[]> dead = new ReferenceQueue<>();
    private Entry[] table = new Entry[1024];
    private int size;

    /** Arrays.hashCode collides often on vertex data (FerriteCore issue 129) */
    static int hash(int[] data) {
        int hash = 0;
        for (int i : data) hash = 31 * hash + HashCommon.murmurHash3(i);
        return hash;
    }

    int[] addOrGet(int[] data) {
        purge();
        int hash = hash(data);
        int slot = HashCommon.mix(hash) & table.length - 1;
        for (Entry e = table[slot]; e != null; e = e.next) {
            if (e.hash != hash) continue;
            int[] kept = e.get();
            if (kept != null && Arrays.equals(kept, data)) return kept;
        }
        table[slot] = new Entry(data, hash, table[slot], dead);
        if (++size > table.length) grow();
        return data;
    }

    private void purge() {
        for (Object gone = dead.poll(); gone != null; gone = dead.poll()) {
            Entry entry = (Entry) gone;
            int slot = HashCommon.mix(entry.hash) & table.length - 1;
            for (Entry e = table[slot], before = null; e != null; before = e, e = e.next) {
                if (e != entry) continue;
                if (before == null) table[slot] = e.next;
                else before.next = e.next;
                size--;
                break;
            }
        }
    }

    private void grow() {
        Entry[] old = table;
        table = new Entry[old.length * 2];
        for (Entry head : old) {
            for (Entry e = head, next; e != null; e = next) {
                next = e.next;
                int slot = HashCommon.mix(e.hash) & table.length - 1;
                e.next = table[slot];
                table[slot] = e;
            }
        }
    }
}
