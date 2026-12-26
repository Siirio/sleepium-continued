package dev.lull.merged.ferritecore;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The map StateDefinition collects a block's states into. It is only walked once by {@link NeighborTables}, so the keys
 * are not hashed unless someone looks one up (a block that keeps vanilla's neighbour table, or a mod).
 */
public final class StateCollector<K, V> extends AbstractMap<K, V> {
    private final List<Map.Entry<K, V>> entries = new ArrayList<>();
    private Map<K, V> lookup;

    /** appends: every state's values differ from the others', StateDefinition builds all their combinations */
    @Override
    public V put(K key, V value) {
        entries.add(new SimpleImmutableEntry<>(key, value));
        lookup = null;
        return null;
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public V get(Object key) {
        return lookup().get(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return lookup().containsKey(key);
    }

    @Override
    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<>() {
            @Override
            public Iterator<Map.Entry<K, V>> iterator() {
                return Collections.unmodifiableList(entries).iterator();
            }

            @Override
            public int size() {
                return entries.size();
            }
        };
    }

    private Map<K, V> lookup() {
        Map<K, V> made = lookup;
        if (made == null) {
            made = new HashMap<>(entries.size() * 2);
            for (Map.Entry<K, V> entry : entries) made.put(entry.getKey(), entry.getValue());
            lookup = made;
        }
        return made;
    }
}
