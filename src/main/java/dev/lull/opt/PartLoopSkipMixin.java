package dev.lull.opt;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Forge's typed entity search (Level.getEntities with a type test: getEntitiesOfClass and friends) walks every part of
 * every multipart mob in the world after the nearby search, asking the type test of each. A test for a class that no
 * part can be (a concrete class that is neither a superclass nor a subclass of Forge's PartEntity) rejects them all, so
 * for such a test the walk is skipped: the same list. Type tests made from an EntityType, interfaces and PartEntity's
 * own family keep the walk. Measured: Critters n' Crawlers' caribou check spent most of its time there near big mobs.
 */
@Mixin(Level.class)
public abstract class PartLoopSkipMixin {
    @Redirect(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;", remap = false))
    private Collection<PartEntity<?>> sleep$parts(Level self, EntityTypeTest<Entity, ?> test, AABB box, Predicate<?> predicate, List<?> out, int max) {
        Collection<PartEntity<?>> parts = self.getPartEntities();
        if (parts.isEmpty() || !dev.lull.optsupport.PartLoopSkip.cannotMatch(test)) return parts;
        if (dev.lull.optsupport.PartLoopSkip.VERIFY) {
            dev.lull.optsupport.PartLoopSkip.verify(test, parts);
            return parts;   // (the check mode keeps the original walk)
        }
        return List.of();
    }
}
