package dev.lull.merged.ferritecore;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * One multipart predicate per meaning, one multipart model per list of parts and one vertex array per quad content, from
 * the start of one model reload to the next, as FerriteCore keeps them. While the reload runs they are held directly.
 * After it, models are still baked (ModernFix bakes most on demand, mods bake their own): predicates stay, and late
 * models and vertex arrays are held weakly, so a dropped model is not kept alive here. Adapted from FerriteCore's
 * Deduplicator (MIT, Copyright (c) 2020 malte0811, see LICENSE beside this file); unlike it, parts keep their order.
 */
public final class ModelCaches {
    private static final Hash.Strategy<int[]> VERTICES = new Hash.Strategy<int[]>() {
        @Override
        public int hashCode(int[] data) {
            return WeakArrays.hash(data);
        }

        @Override
        public boolean equals(int[] a, int[] b) {
            return Arrays.equals(a, b);
        }
    };

    /** a late model and the parts it was made of, so the entry can go once the model has */
    private static final class Late extends WeakReference<Object> {
        private final List<?> parts;

        private Late(List<?> parts, Object model, ReferenceQueue<Object> dead) {
            super(model, dead);
            this.parts = parts;
        }
    }

    private static long generation;
    // null until the first reload
    private static Map<Object, Map<String, Predicate<?>>> conditions;
    private static Map<List<?>, Predicate<?>> all;
    private static Map<List<?>, Predicate<?>> any;
    // held directly while a reload runs, null after it
    private static Map<List<?>, Object> models;
    private static ObjectOpenCustomHashSet<int[]> vertices;
    // for what is baked after it, null while it runs
    private static Map<List<?>, Late> lateModels;
    private static WeakArrays lateVertices;
    private static final ReferenceQueue<Object> DEAD = new ReferenceQueue<>();

    private ModelCaches() {}

    /** the first predicate made for this property object and this "value" text of the model file */
    @SuppressWarnings("unchecked") // one property belongs to one kind of state
    public static synchronized <T> Predicate<T> condition(Object property, String value, Predicate<T> made) {
        if (conditions == null) return made;
        return (Predicate<T>) conditions.computeIfAbsent(property, p -> new HashMap<>()).computeIfAbsent(value, v -> made);
    }

    public static synchronized <T> Predicate<T> allOf(List<Predicate<T>> parts) {
        return combined(all, parts, true);
    }

    public static synchronized <T> Predicate<T> anyOf(List<Predicate<T>> parts) {
        return combined(any, parts, false);
    }

    /** the same parts in any order are one meaning; the one kept tests them in the order first seen */
    @SuppressWarnings("unchecked") // equal parts test the same kind of state
    private static <T> Predicate<T> combined(Map<List<?>, Predicate<?>> cache, List<Predicate<T>> parts, boolean every) {
        List<Object> meaning = null;
        if (cache != null) {
            meaning = new ArrayList<>(parts);
            meaning.sort(Comparator.comparingInt(System::identityHashCode));
            Predicate<?> known = cache.get(meaning);
            if (known != null) return (Predicate<T>) known;
        }
        Predicate<T>[] kept = parts.toArray(new Predicate[0]);
        Predicate<T> made = state -> {
            for (Predicate<T> part : kept) if (part.test(state) != every) return !every;
            return every;
        };
        if (cache != null) cache.put(meaning, made);
        return made;
    }

    /** {@code create} runs outside the lock: a model's constructor calls into its parts, which may be another mod's */
    public static <E, M> M model(List<E> parts, Function<List<E>, M> create) {
        M known = known(parts);
        return known != null ? known : keep(parts, create.apply(parts));
    }

    @SuppressWarnings("unchecked") // one kind of model is kept per kind of part list
    private static synchronized <M> M known(List<?> parts) {
        if (models != null) return (M) models.get(parts);
        if (lateModels == null) return null;
        for (Object gone = DEAD.poll(); gone != null; gone = DEAD.poll()) lateModels.remove(((Late) gone).parts, gone);
        Late late = lateModels.get(parts);
        return late == null ? null : (M) late.get();
    }

    @SuppressWarnings("unchecked") // as above
    private static synchronized <M> M keep(List<?> parts, M made) {
        M first = known(parts);
        if (first != null) return first;
        if (models != null) models.put(parts, made);
        else if (lateModels != null) lateModels.put(parts, new Late(parts, made, DEAD));
        return made;
    }

    /** for the vertex data of a baked quad; whoever reads the quad sees the same numbers as before */
    public static synchronized int[] vertices(int[] data) {
        if (data == null) return null;
        if (vertices != null) return vertices.addOrGet(data);
        return lateVertices != null ? lateVertices.addOrGet(data) : data;
    }

    /** starts a reload's tables; the number is what {@link #end} takes */
    public static synchronized long begin() {
        conditions = new IdentityHashMap<>();
        all = new HashMap<>();
        any = new HashMap<>();
        models = new HashMap<>();
        vertices = new ObjectOpenCustomHashSet<>(VERTICES);
        lateModels = null;
        lateVertices = null;
        return ++generation;
    }

    /** that reload is over: hold what comes later weakly; an older reload finishing late leaves a newer one's alone */
    public static synchronized void end(long started) {
        if (started != generation) return;
        models = null;
        vertices = null;
        lateModels = new HashMap<>();
        lateVertices = new WeakArrays();
    }
}
