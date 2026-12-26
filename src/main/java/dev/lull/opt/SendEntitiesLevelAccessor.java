package dev.lull.opt;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** SendEntities' way to the level's entity sections */
@Mixin(ServerLevel.class)
public interface SendEntitiesLevelAccessor {
    @Accessor("entityManager")
    PersistentEntitySectionManager<Entity> sleep$entityManager();
}
