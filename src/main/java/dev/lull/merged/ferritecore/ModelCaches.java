package dev.lull.merged.ferritecore;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One multipart predicate per meaning, one multipart model per list of parts and one vertex array per quad content.
 * Keeps things only between {@link #begin} and {@link #end} (one model reload): the models keep what they use, and
 * whatever bakes later (ModernFix's on-demand models, a mod's models built while playing) passes through, so nothing
 * can pile up. Adapted from FerriteCore's Deduplicator (MIT, Copyright (c) 2020 malte0811, see LICENSE beside this file); unlike it, parts keep their order.
 */
public final class ModelCaches {
    private static final Hash.Strategy<int[]> VERTICES = new Hash.Strategy<int[]>() {
        /** Arrays.hashCode collides often on vertex data (FerriteCore issue 129) */
        @Override
        public int hashCode(int[] data) {
            int hash = 0;
            for (int i : data) hash = 31 * hash + HashCommon.murmurHash3(i);
            return hash;
        }

        @Override
        public boolean equals(int[] a, int[] b) {
            return Arrays.equals(a, b);
        }
    };
    private static boolean open;
    private static Map<Object, Map<String, Predicate<?>>> conditions;
    private static Map<List<?>, Predicate<?>> all;
    private static Map<List<?>, Predicate<?>> any;
    private static Map<List<?>, Object> models;
    private static ObjectOpenCustomHashSet<int[]> vertices;

    private ModelCaches() {}

    /** the first predicate made for this property object and this "value" text of the model file */
    @SuppressWarnings("unchecked") // one property belongs to one kind of state
    public static synchronized <T> Predicate<T> condition(Object property, String value, Predicate<T> made) {
        if (!open) return made;
        return (Predicate<T>) conditions.computeIfAbsent(property, p -> new HashMap<>()).computeIfAbsent(value, v -> made);
    }

    @SuppressWarnings("unchecked") // equal parts test the same kind of state
    public static synchronized <T> Predicate<T> allOf(List<Predicate<T>> parts) {
        Predicate<?> known = open ? all.get(parts) : null;
        if (known != null) return (Predicate<T>) known;
        List<Predicate<T>> kept = new ArrayList<>(parts);
        Predicate<T> made = state -> {
            for (Predicate<T> part : kept) if (!part.test(state)) return false;
            return true;
        };
        if (open) all.put(kept, made);
        return made;
    }

    @SuppressWarnings("unchecked") // equal parts test the same kind of state
    public static synchronized <T> Predicate<T> anyOf(List<Predicate<T>> parts) {
        Predicate<?> known = open ? any.get(parts) : null;
        if (known != null) return (Predicate<T>) known;
        List<Predicate<T>> kept = new ArrayList<>(parts);
        Predicate<T> made = state -> {
            for (Predicate<T> part : kept) if (part.test(state)) return true;
            return false;
        };
        if (open) any.put(kept, made);
        return made;
    }

    /** {@code create} runs outside the lock: a model's constructor calls into its parts, which may be another mod's */
    public static <E, M> M model(List<E> parts, Function<List<E>, M> create) {
        M known = known(parts);
        return known != null ? known : keep(parts, create.apply(parts));
    }

    @SuppressWarnings("unchecked") // one kind of model is kept per kind of part list
    private static synchronized <M> M known(List<?> parts) {
        return open ? (M) models.get(parts) : null;
    }

    @SuppressWarnings("unchecked") // as above
    private static synchronized <M> M keep(List<?> parts, M made) {
        Object first = open ? models.putIfAbsent(parts, made) : null;
        return first != null ? (M) first : made;
    }

    /** for the vertex data of a baked quad; whoever reads the quad sees the same numbers as before */
    public static synchronized int[] vertices(int[] data) {
        return open ? vertices.addOrGet(data) : data;
    }

    public static synchronized void begin() {
        open = true;
        conditions = new IdentityHashMap<>();
        all = new HashMap<>();
        any = new HashMap<>();
        models = new HashMap<>();
        vertices = new ObjectOpenCustomHashSet<>(VERTICES);
    }

    public static synchronized void end() {
        open = false;
        conditions = null;
        all = null;
        any = null;
        models = null;
        vertices = null;
    }
}
