package dev.lull.optsupport;

import java.util.Collection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraftforge.entity.PartEntity;

/**
 * PartLoopSkipMixin's rule. EntityTypeTest.forClass(c) answers {@code c.isInstance(o) ? o : null}; every part is an
 * instance of a subclass of PartEntity, so a part passes only when c is that subclass or one of its superclasses (then c
 * is PartEntity, a class between, or Entity / Object) or an interface. A concrete c outside that family passes none.
 */
public final class PartLoopSkip {
    private PartLoopSkip() {}

    public static final boolean VERIFY = Boolean.getBoolean("lab.verify.PartLoopSkipMixin");

    /** the one anonymous class behind EntityTypeTest.forClass */
    private static final Class<?> FOR_CLASS = EntityTypeTest.forClass(Entity.class).getClass();

    private static final ClassValue<Boolean> NO_PART = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> c) {
            return !c.isInterface() && !c.isAssignableFrom(PartEntity.class) && !PartEntity.class.isAssignableFrom(c);
        }
    };

    /** true when no part entity can pass this type test */
    public static boolean cannotMatch(EntityTypeTest<?, ?> test) {
        return test.getClass() == FOR_CLASS && NO_PART.get(test.getBaseClass());
    }

    private static long checks, parts, mismatches;

    /** check mode: the walk the rule skips, done anyway - a part that passes the test is a mismatch */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void verify(EntityTypeTest test, Collection<PartEntity<?>> all) {
        checks++;
        for (PartEntity<?> p : all) {
            parts++;
            if (((EntityTypeTest<Entity, ?>) test).tryCast(p) != null) {
                mismatches++;
                System.out.println("[sleep/verify] PartLoopSkipMixin MISMATCH: " + p.getClass().getName() + " passes the test for " + test.getBaseClass().getName() + " (" + mismatches + ")");
            }
        }
        HotspotHooks.verifyLog("PartLoopSkipMixin", "searches whose part walk would be skipped " + checks + ", parts tested " + parts + ", mismatches " + mismatches
                + " (last test: " + test.getBaseClass().getSimpleName() + ")", checks);
    }
}
