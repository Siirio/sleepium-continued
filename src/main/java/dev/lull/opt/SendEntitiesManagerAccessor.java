package dev.lull.opt;

import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** SendEntities' way to the level's entity sections */
@Mixin(PersistentEntitySectionManager.class)
public interface SendEntitiesManagerAccessor {
    @Accessor("sectionStorage")
    EntitySectionStorage<?> sleep$sectionStorage();
}
