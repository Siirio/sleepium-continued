package dev.lull.optsupport;

/**
 * IrisDimensionShareMixin's rule and check mode. The rule: an id equal to Iris.lastDimension is answered with that very
 * object (Emberlens' dimension-change check then compares equal ids as equal). Check mode
 * ({@code -Dlab.verify.IrisDimensionShareMixin=true}): the rule is not used; the pipeline Emberlens destroys and the one
 * it builds next for an equal dimension are compared by their settings (every plain field: numbers, flags, texts,
 * enums; sizes of collections and arrays; the kind of every object field, and the plain fields of Iris' own objects one
 * level down). GL object names (ids) are new on every build and are listed apart.
 */
public final class IrisDimensionShare {
    private IrisDimensionShare() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.IrisDimensionShareMixin");

    private static java.lang.reflect.Field last;
    private static boolean searched;
    public static long shared;

    private static Object lastDimension() {
        if (!searched) {
            searched = true;
            try {
                last = Class.forName("net.irisshaders.iris.Iris").getField("lastDimension");
            } catch (ReflectiveOperationException e) {
                System.out.println("[sleep/opt] IrisDimensionShareMixin off: Iris.lastDimension not found (" + e + ")");
            }
        }
        try {
            return last == null ? null : last.get(null);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** the shared id for this answer of getCurrentDimension, or null to keep it */
    public static Object shared(Object id) {
        if (VERIFY || id == null) return null;
        Object l = lastDimension();
        if (l == null || l == id || !l.equals(id)) return null;
        shared++;
        if (shared <= 3) System.out.println("[sleep/opt] IrisDimensionShareMixin: the same dimension " + id + " - the shader pipeline is kept");
        return l;
    }

    private static java.util.Map<String, String> before;
    private static Object beforePipeline;
    private static long checks, differing;

    /** check mode: PipelineManager.destroyPipeline is about to destroy its current pipeline */
    public static void before(Object manager) {
        if (!VERIFY) return;
        Object p = field(manager, "pipeline");
        if (p == null || p.getClass().getName().contains("Vanilla")) return;
        beforePipeline = p;
        before = fingerprint(p);
    }

    /** check mode: preparePipeline returned; a new pipeline after a destroy is compared */
    public static void after(Object dimension, Object pipeline) {
        if (!VERIFY || before == null || pipeline == null || pipeline == beforePipeline) return;
        java.util.Map<String, String> now = fingerprint(pipeline);
        checks++;
        java.util.List<String> diffs = new java.util.ArrayList<>(), ids = new java.util.ArrayList<>();
        java.util.Set<String> keys = new java.util.TreeSet<>(before.keySet());
        keys.addAll(now.keySet());
        for (String k : keys) {
            String a = before.get(k), b = now.get(k);
            if (java.util.Objects.equals(a, b)) continue;
            (glName(k) ? ids : diffs).add(k + ": " + a + " -> " + b);
        }
        if (!diffs.isEmpty()) differing++;
        System.out.println("[sleep/verify] IrisDimensionShareMixin: pipeline rebuilt for " + dimension + " compared with the one destroyed: " + keys.size() + " values, "
                + diffs.size() + " differ" + (diffs.isEmpty() ? "" : " " + diffs) + "; GL names differing " + ids.size() + (ids.isEmpty() ? "" : " " + ids)
                + " (checks " + checks + ", with differences " + differing + ")");
        before = null;
        beforePipeline = null;
    }

    /** a value that is a GL object's name: new on every build by nature */
    private static boolean glName(String key) {
        String k = key.toLowerCase(java.util.Locale.ROOT);
        return k.endsWith("id") || k.contains(".id") || k.contains("glid") || k.contains("handle") || k.contains("framebuffer") || k.contains("program") || k.contains("texture");
    }

    private static Object field(Object o, String name) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        return null;
    }

    static java.util.Map<String, String> fingerprint(Object root) {
        java.util.Map<String, String> out = new java.util.TreeMap<>();
        walk(root, root.getClass().getSimpleName(), 0, out);
        return out;
    }

    private static void walk(Object o, String path, int depth, java.util.Map<String, String> out) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                Object v;
                try {
                    f.setAccessible(true);
                    v = f.get(o);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    continue;
                }
                String key = path + "." + f.getName();
                if (v == null) out.put(key, "null");
                else if (v instanceof Number || v instanceof Boolean || v instanceof Character || v instanceof CharSequence || v instanceof Enum<?>) out.put(key, String.valueOf(v));
                else if (v.getClass().isArray()) out.put(key, "array[" + java.lang.reflect.Array.getLength(v) + "]");
                else if (v instanceof java.util.Collection<?> col) out.put(key, v.getClass().getSimpleName() + "[" + col.size() + "]");
                else if (v instanceof java.util.Map<?, ?> m) out.put(key, v.getClass().getSimpleName() + "[" + m.size() + "]");
                else if (v instanceof java.util.Optional<?> opt) out.put(key, opt.isPresent() ? "present " + opt.get().getClass().getSimpleName() : "empty");
                else {
                    out.put(key, v.getClass().getName());
                    if (depth == 0 && v.getClass().getName().startsWith("net.irisshaders.")) walk(v, key, depth + 1, out);
                }
            }
    }
}
