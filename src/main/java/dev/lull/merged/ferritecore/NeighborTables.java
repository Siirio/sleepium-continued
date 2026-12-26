package dev.lull.merged.ferritecore;

import com.google.common.collect.ForwardingTable;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * One block's states in a mixed-radix array: a state's neighbour is an index step away. Vanilla keeps a table of all
 * neighbours in every state; here a block keeps one array and a state keeps its index. The same index gives the state's
 * own property values ({@link StateMaps}). The idea of FerriteCore's FastMap (MIT, Copyright (c) 2020 malte0811, see
 * LICENSE beside this file), written anew.
 */
public final class NeighborTables<K, V, S> {
    /** one per property instance, shared by every block that has it */
    private static final Map<Object, Column<?>> COLUMNS = new Reference2ObjectOpenHashMap<>();
    /**
     * The first blocks with a set of properties give each state a view of its values; later ones have the states share
     * full maps ({@link Shared}), which from about this many blocks cost less than a view per state and read as fast as
     * vanilla's.
     */
    static final int VIEW_BLOCKS = 3;
    /** property instances of a block, in order -> blocks built with them */
    private static final Object2IntOpenCustomHashMap<Object[]> BLOCKS = new Object2IntOpenCustomHashMap<>(IdentityArrays.STRATEGY);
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

    /** a property's values and the digit of each, both in the property's own order */
    private record Column<V>(Object2IntMap<V> digits, Object[] values) {}

    private final K[] properties;
    private final Object2IntMap<V>[] digits;
    private final Object[][] values;
    private final int[] strides;
    private final Object[] states;
    private boolean viewMaps;

    private NeighborTables(K[] properties, Object2IntMap<V>[] digits, Object[][] values, int[] strides, Object[] states) {
        this.values = values;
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
        Object[][] values = new Object[properties.length][];
        long size = 1;
        for (int i = 0; i < properties.length; i++) {
            Column<V> column = columnOf(properties[i], valuesOf);
            digits[i] = column.digits();
            values[i] = column.values();
            strides[i] = (int) size;
            size *= digits[i].size();
            if (size > states.size()) return null;
        }
        if (size != states.size()) return null;
        NeighborTables<K, V, S> block = new NeighborTables<>(properties, digits, values, strides, new Object[(int) size]);
        for (Map.Entry<? extends Map<K, V>, S> state : states.entrySet()) {
            int index = block.indexOf(state.getKey());
            if (index < 0) return null;
            block.states[index] = state.getValue();
        }
        // one property: a shared one-entry map is as small as a view
        block.viewMaps = properties.length > 1 && blocksBefore(properties) < VIEW_BLOCKS;
        return block;
    }

    private static synchronized int blocksBefore(Object[] properties) {
        return BLOCKS.addTo(properties, 1);
    }

    @SuppressWarnings("unchecked") // the column of a property is always built from that property's own values
    private static synchronized <K, V> Column<V> columnOf(K property, Function<K, ? extends Collection<? extends V>> valuesOf) {
        Column<V> known = (Column<V>) COLUMNS.get(property);
        if (known != null) return known;
        Object2IntLinkedOpenHashMap<V> digits = new Object2IntLinkedOpenHashMap<>();
        digits.defaultReturnValue(-1);
        for (V value : valuesOf.apply(property)) digits.putIfAbsent(value, digits.size());
        digits.trim();
        Column<V> made = new Column<>(digits, digits.keySet().toArray());
        COLUMNS.put(property, made);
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

    /**
     * What a state holds in place of vanilla's table; {@code get(property, value)} is setValue's path, the rest is built
     * when asked. It is also what the state's {@link StateMaps value map} reads: {@code apply} is the state's own value,
     * {@code getAsInt} the number of properties, {@code get()} a full copy of the map.
     */
    final class View extends ForwardingTable<K, V, S> implements Function<Object, Object>, IntSupplier, Supplier<Object> {
        private final int index;

        private View(int index) {
            this.index = index;
        }

        @Override
        public S get(Object property, Object value) {
            return neighbor(index, property, value);
        }

        @Override
        public Object apply(Object property) {
            int i = position(property);
            return i < 0 ? null : value(i);
        }

        @Override
        public int getAsInt() {
            return properties.length;
        }

        @Override
        public Object get() {
            ImmutableMap.Builder<Object, Object> copy = ImmutableMap.builderWithExpectedSize(properties.length);
            for (int i = 0; i < properties.length; i++) copy.put(properties[i], value(i));
            return copy.build();
        }

        private Object value(int i) {
            return values[i][index / strides[i] % values[i].length];
        }

        /** whether a view may stand for this map: same key and value objects in the same order */
        boolean standsFor(Map<?, ?> own) {
            if (!viewMaps || own.size() != properties.length) return false;
            int i = 0;
            for (Map.Entry<?, ?> entry : own.entrySet()) {
                if (entry.getKey() != properties[i] || entry.getValue() != value(i)) return false;
                i++;
            }
            return true;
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
