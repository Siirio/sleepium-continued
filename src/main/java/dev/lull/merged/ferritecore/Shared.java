package dev.lull.merged.ferritecore;

import com.google.common.collect.ImmutableMap;
import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.booleans.BooleanArrays;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import java.util.Iterator;
import java.util.Map;

/**
 * One instance for the equal immutable data of many block states. Two property maps are the same here only with the same
 * key and value objects in the same order, so whoever reads the shared one sees exactly what its own map held. Blocks
 * with the same properties (stairs, slabs, fences...) then share one map per combination; which states get a shared map
 * and which a view is {@link StateMaps}'s choice.
 */
public final class Shared {
    private static final ObjectOpenCustomHashSet<Map<?, ?>> MAPS = new ObjectOpenCustomHashSet<>(new Hash.Strategy<Map<?, ?>>() {
        @Override
        public int hashCode(Map<?, ?> map) {
            int hash = 1;
            for (Map.Entry<?, ?> e : map.entrySet())
                hash = 31 * (31 * hash + System.identityHashCode(e.getKey())) + System.identityHashCode(e.getValue());
            return hash;
        }

        @Override
        public boolean equals(Map<?, ?> a, Map<?, ?> b) {
            if (a == b) return true;
            if (a == null || b == null || a.size() != b.size()) return false;
            Iterator<? extends Map.Entry<?, ?>> others = b.entrySet().iterator();
            for (Map.Entry<?, ?> e : a.entrySet()) {
                Map.Entry<?, ?> other = others.next();
                if (e.getKey() != other.getKey() || e.getValue() != other.getValue()) return false;
            }
            return true;
        }
    });
    private static final ObjectOpenCustomHashSet<boolean[]> FLAGS = new ObjectOpenCustomHashSet<>(BooleanArrays.HASH_STRATEGY);

    private Shared() {}

    @SuppressWarnings("unchecked") // equal only with identical keys and values, so of the same types
    public static synchronized <K, V> ImmutableMap<K, V> map(ImmutableMap<K, V> map) {
        return (ImmutableMap<K, V>) MAPS.addOrGet(map);
    }

    /** for arrays nobody writes after they are filled */
    public static synchronized boolean[] flags(boolean[] flags) {
        return FLAGS.addOrGet(flags);
    }
}
