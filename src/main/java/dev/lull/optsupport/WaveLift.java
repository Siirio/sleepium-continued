package dev.lull.optsupport;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Entity;

/**
 * Whitecap lifts an entity that floats on a wave at the dispatcher call of renderEntity. A worker job needs that height
 * before it draws, or its bytes do not match the call and the render thread draws the entity again. So it is asked here,
 * on the render thread (Whitecap's table is not for several threads; it answers the same within one frame). 0 without
 * Whitecap, and for an entity that is not on a wave.
 */
public final class WaveLift {
    private static final MethodHandle OFFSET = find();

    private WaveLift() {}

    public static double of(Entity e, float partialTick) {
        if (OFFSET == null) return 0;
        try {
            return (double) OFFSET.invokeExact(e, partialTick);
        } catch (Throwable t) {
            throw new IllegalStateException("Whitecap's EntityBob.offset failed", t);
        }
    }

    private static MethodHandle find() {
        try {
            Class<?> bob = Class.forName("dev.fallingcloud.whitecap.physics.EntityBob", false, WaveLift.class.getClassLoader());
            return MethodHandles.publicLookup().findStatic(bob, "offset", MethodType.methodType(double.class, Entity.class, float.class));
        } catch (ClassNotFoundException e) {
            return null;
        } catch (ReflectiveOperationException e) {
            System.out.println("[sleep/opt] parallel render: Whitecap's wave height not found, floating entities are drawn on the render thread: " + e);
            return null;
        }
    }
}
