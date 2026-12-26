package dev.lull.merged.ferritecore;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Table;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What a state keeps as its property values: a view that reads them from the block's {@link NeighborTables} index, or a
 * full map shared with other states. A view has to be an ImmutableMap, whose abstract methods are package private, so its
 * class is written here and defined beside ImmutableMap (FerriteCore does the same with prebuilt classes; MIT, see
 * LICENSE beside this file). It names only Guava and Java types: Guava's class loader sees nothing of this mod. Where the
 * class cannot be defined, states share full maps.
 */
public final class StateMaps {
    private static final Logger LOG = LoggerFactory.getLogger("Sleepium");
    private static final String NAME = "com/google/common/collect/SleepiumStateMap";
    private static final String MAP = "com/google/common/collect/ImmutableMap";
    private static final String SOURCE = "java/util/function/Function";
    private static final MethodHandle VIEW = define();

    private StateMaps() {}

    /** {@code table} is what {@link NeighborTables#tableFor} gave for the state that has {@code values} */
    @SuppressWarnings("unchecked") // the view returns the objects of the map it stands for
    public static <K, V> ImmutableMap<K, V> compact(ImmutableMap<K, V> values, Table<K, V, ?> table) {
        if (VIEW != null && table instanceof NeighborTables<?, ?, ?>.View view && view.standsFor(values)) {
            try {
                return (ImmutableMap<K, V>) (Object) VIEW.invokeExact((Function<?, ?>) view);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        }
        return Shared.map(values);
    }

    private static MethodHandle define() {
        try {
            MethodHandles.Lookup beside = MethodHandles.privateLookupIn(ImmutableMap.class, MethodHandles.lookup());
            Class<?> made = beside.defineClass(bytes());
            return beside.findConstructor(made, MethodType.methodType(void.class, Function.class))
                    .asType(MethodType.methodType(Object.class, Function.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("Property value views are not available, block states share full maps instead", e);
            return null;
        }
    }

    private static byte[] bytes() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER, NAME, null, MAP, null);
        writer.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "state", "L" + SOURCE + ";", null, null).visitEnd();

        MethodVisitor init = method(writer, Opcodes.ACC_PUBLIC, "<init>", "(L" + SOURCE + ";)V");
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, MAP, "<init>", "()V", false);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitVarInsn(Opcodes.ALOAD, 1);
        init.visitFieldInsn(Opcodes.PUTFIELD, NAME, "state", "L" + SOURCE + ";");
        end(init, Opcodes.RETURN);

        MethodVisitor get = method(writer, Opcodes.ACC_PUBLIC, "get", "(Ljava/lang/Object;)Ljava/lang/Object;");
        state(get);
        get.visitVarInsn(Opcodes.ALOAD, 1);
        get.visitMethodInsn(Opcodes.INVOKEINTERFACE, SOURCE, "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true);
        end(get, Opcodes.ARETURN);

        MethodVisitor size = method(writer, Opcodes.ACC_PUBLIC, "size", "()I");
        String sized = IntSupplier.class.getName().replace('.', '/');
        state(size);
        size.visitTypeInsn(Opcodes.CHECKCAST, sized);
        size.visitMethodInsn(Opcodes.INVOKEINTERFACE, sized, "getAsInt", "()I", true);
        end(size, Opcodes.IRETURN);

        MethodVisitor partial = method(writer, 0, "isPartialView", "()Z");
        partial.visitInsn(Opcodes.ICONST_0);
        end(partial, Opcodes.IRETURN);

        // the three views are made anew from a copy each time: a state keeps none of them
        String set = "com/google/common/collect/ImmutableSet";
        String collection = "com/google/common/collect/ImmutableCollection";
        String[][] views = {{"entrySet", "createEntrySet", set}, {"keySet", "createKeySet", set}, {"values", "createValues", collection}};
        String supplier = Supplier.class.getName().replace('.', '/');
        for (String[] view : views) {
            for (int i = 0; i < 2; i++) {
                MethodVisitor of = method(writer, i == 0 ? Opcodes.ACC_PUBLIC : 0, view[i], "()L" + view[2] + ";");
                state(of);
                of.visitTypeInsn(Opcodes.CHECKCAST, supplier);
                of.visitMethodInsn(Opcodes.INVOKEINTERFACE, supplier, "get", "()Ljava/lang/Object;", true);
                of.visitTypeInsn(Opcodes.CHECKCAST, MAP);
                of.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MAP, view[0], "()L" + view[2] + ";", false);
                end(of, Opcodes.ARETURN);
            }
        }
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static MethodVisitor method(ClassWriter writer, int access, String name, String descriptor) {
        MethodVisitor method = writer.visitMethod(access, name, descriptor, null, null);
        method.visitCode();
        return method;
    }

    private static void state(MethodVisitor method) {
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, NAME, "state", "L" + SOURCE + ";");
    }

    private static void end(MethodVisitor method, int back) {
        method.visitInsn(back);
        method.visitMaxs(0, 0);
        method.visitEnd();
    }
}
