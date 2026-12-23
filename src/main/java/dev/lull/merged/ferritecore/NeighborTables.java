package dev.lull.merged.ferritecore;

import com.google.common.collect.ForwardingTable;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;

/**
 * One block's states in a mixed-radix array: a state's neighbour is an index step away. Vanilla keeps a table of all
 * neighbours in every state; here a block keeps one array and a state keeps its index. The idea of FerriteCore's FastMap
 * (MIT, Copyright (c) 2020 malte0811, see LICENSE beside this file), written anew.
 */
public final class NeighborTables<K, V, S> {
    /** property -> (value -> its digit), one per property instance, shared by every block that has it */
    private static final Map<Object, Object2IntMap<?>> DIGITS = new Reference2ObjectOpenHashMap<>();
    /** the block whose states this thread is filling: StateDefinition calls once per state, in a row */
    private static final ThreadLocal<Filling> FILLING = new ThreadLocal<>();

    private static final class Filling {
        private final Map<?, ?> states;
        private final NeighborTables<?, ?, ?> block;
        private int left;

        private Filling(Map<?, ?> states, NeighborTables<?, ?, ?> block) {
            this.states = states;
            this.block = block;
            this.left = states.size();
        }
    }

    private final K[] properties;
    private final Object2IntMap<V>[] digits;
    private final int[] strides;
    private final Object[] states;

    private NeighborTables(K[] properties, Object2IntMap<V>[] digits, int[] strides, Object[] states) {
        this.properties = properties;
        this.digits = digits;
        this.strides = strides;
        this.states = states;
    }

    /**
     * The neighbour table of the state that has {@code values}, one of the block's {@code states}; null when the states
     * are not every combination of the property values (the caller then keeps vanilla's table).
     */
    @SuppressWarnings("unchecked") // the pending block was built from the same states map, so it has the same types
    public static <K, V, S> Table<K, V, S> tableFor(Map<? extends Map<K, V>, S> states, Map<K, V> values,
            Function<K, ? extends Collection<? extends V>> valuesOf) {
        Filling filling = FILLING.get();
        if (filling == null || filling.states != states) {
            filling = new Filling(states, build(states, values, valuesOf));
            FILLING.set(filling);
        }
        if (--filling.left == 0) FILLING.remove();
        NeighborTables<K, V, S> block = (NeighborTables<K, V, S>) filling.block;
        if (block == null) return null;
        int index = block.indexOf(values);
        return index < 0 ? null : block.new View(index);
    }

    @SuppressWarnings("unchecked") // generic arrays
    private static <K, V, S> NeighborTables<K, V, S> build(Map<? extends Map<K, V>, S> states, Map<K, V> first,
            Function<K, ? extends Collection<? extends V>> valuesOf) {
        K[] properties = (K[]) first.keySet().toArray();
        Object2IntMap<V>[] digits = (Object2IntMap<V>[]) new Object2IntMap<?>[properties.length];
        int[] strides = new int[properties.length];
        long size = 1;
        for (int i = 0; i < properties.length; i++) {
            digits[i] = digitsOf(properties[i], valuesOf);
            strides[i] = (int) size;
            size *= digits[i].size();
            if (size > states.size()) return null;
        }
        if (size != states.size()) return null;
        NeighborTables<K, V, S> block = new NeighborTables<>(properties, digits, strides, new Object[(int) size]);
        for (Map.Entry<? extends Map<K, V>, S> state : states.entrySet()) {
            int index = block.indexOf(state.getKey());
            if (index < 0) return null;
            block.states[index] = state.getValue();
        }
        return block;
    }

    @SuppressWarnings("unchecked") // the digits of a property are always built from that property's own values
    private static synchronized <K, V> Object2IntMap<V> digitsOf(K property, Function<K, ? extends Collection<? extends V>> valuesOf) {
        Object2IntMap<V> known = (Object2IntMap<V>) DIGITS.get(property);
        if (known != null) return known;
        Object2IntLinkedOpenHashMap<V> made = new Object2IntLinkedOpenHashMap<>();
        made.defaultReturnValue(-1);
        for (V value : valuesOf.apply(property)) made.putIfAbsent(value, made.size());
        made.trim();
        DIGITS.put(property, made);
        return made;
    }

    private int indexOf(Map<K, V> values) {
        if (values.size() != properties.length) return -1;
        int index = 0;
        for (int i = 0; i < properties.length; i++) {
            int digit = digits[i].getInt(values.get(properties[i]));
            if (digit < 0) return -1;
            index += digit * strides[i];
        }
        return index;
    }

    /** found as vanilla's table finds its row: the same object, else an equal one */
    private int position(Object property) {
        for (int i = 0; i < properties.length; i++) if (properties[i] == property) return i;
        for (int i = 0; i < properties.length; i++) if (properties[i].equals(property)) return i;
        return -1;
    }

    /** null for an unknown property or value, and for the state's own value (vanilla's table has no such cell) */
    @SuppressWarnings("unchecked") // the array only ever holds the S values of the states map
    private S neighbor(int index, Object property, Object value) {
        int i = position(property);
        if (i < 0) return null;
        int digit = digits[i].getInt(value);
        if (digit < 0) return null;
        int step = digit - index / strides[i] % digits[i].size();
        return step == 0 ? null : (S) states[index + step * strides[i]];
    }

    /** what a state holds in place of vanilla's table; {@code get} is setValue's path, the rest is built when asked */
    private final class View extends ForwardingTable<K, V, S> {
        private final int index;

        private View(int index) {
            this.index = index;
        }

        @Override
        public S get(Object property, Object value) {
            return neighbor(index, property, value);
        }

        @Override
        protected Table<K, V, S> delegate() {
            ImmutableTable.Builder<K, V, S> copy = ImmutableTable.builder();
            for (int i = 0; i < properties.length; i++)
                for (V value : digits[i].keySet()) {
                    S neighbor = neighbor(index, properties[i], value);
                    if (neighbor != null) copy.put(properties[i], value, neighbor);
                }
            return copy.build();
        }
    }
}
