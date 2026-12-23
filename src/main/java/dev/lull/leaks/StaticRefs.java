package dev.lull.leaks;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;

/**
 * References reached from a class's static state by a dotted path: each step a field name, or {@code name()} for a
 * method without arguments. Names only, so a mod that is not compiled against (or a private field of ours) can be let go.
 */
public final class StaticRefs {
    private StaticRefs() {}

    /** the object holding the last step of the path and that step's name */
    private record End(Class<?> type, Object holder, String name) {}

    /** null when a step before the last holds nothing */
    private static End end(Class<?> root, String path) throws ReflectiveOperationException {
        String[] steps = path.split("\\.");
        Class<?> type = root;
        Object holder = null;
        for (int i = 0; i < steps.length - 1; i++) {
            holder = read(type, holder, steps[i]);
            if (holder == null) return null;
            type = holder.getClass();
        }
        return new End(type, holder, steps[steps.length - 1]);
    }

    private static Object read(Class<?> type, Object holder, String step) throws ReflectiveOperationException {
        if (step.endsWith("()")) return invoke(method(type, step.substring(0, step.length() - 2)), holder);
        return field(type, step).get(holder);
    }

    public static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getName().equals(name)) {
                    f.setAccessible(true);
                    return f;
                }
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Method method(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 0) {
                    m.setAccessible(true);
                    return m;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name + "()");
    }

    private static Object invoke(Method m, Object holder) throws ReflectiveOperationException {
        try {
            return m.invoke(holder);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(m + " failed", e.getCause());
        }
    }

    public static void set(Class<?> root, String path, Object value) throws ReflectiveOperationException {
        End e = end(root, path);
        if (e != null) field(e.type(), e.name()).set(e.holder(), value);
    }

    /** a map or collection emptied, an array filled with null, anything else asked to clear() itself */
    public static void clear(Class<?> root, String path) throws ReflectiveOperationException {
        End e = end(root, path);
        if (e == null) return;
        Object value = field(e.type(), e.name()).get(e.holder());
        if (value instanceof Map<?, ?> map) map.clear();
        else if (value instanceof Collection<?> all) all.clear();
        else if (value instanceof Object[] array) Arrays.fill(array, null);
        else if (value != null) invoke(method(value.getClass(), "clear"), value);
    }

    public static void removeKey(Class<?> root, String path, Object key) throws ReflectiveOperationException {
        End e = end(root, path);
        if (e == null || key == null) return;
        if (field(e.type(), e.name()).get(e.holder()) instanceof Map<?, ?> map) map.remove(key);
    }

    public static void call(Class<?> root, String path) throws ReflectiveOperationException {
        End e = end(root, path);
        if (e != null) invoke(method(e.type(), e.name()), e.holder());
    }
}
