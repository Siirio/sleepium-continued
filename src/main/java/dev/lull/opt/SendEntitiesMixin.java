package dev.lull.opt;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import org.apache.commons.lang3.mutable.MutableObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * lab.opt.SendEntities: a chunk sent to a player looks at the entities of that chunk's sections, not at every tracked
 * entity of the level. Vanilla's loop body is unchanged; only what it walks.
 */
@Mixin(ChunkMap.class)
public abstract class SendEntitiesMixin {
    @Shadow @Final ServerLevel level;

    @SuppressWarnings("unchecked")
    @Redirect(method = "playerLoadedChunk",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;values()Lit/unimi/dsi/fastutil/objects/ObjectCollection;", remap = false))
    private ObjectCollection<?> sleep$inChunk(Int2ObjectMap<?> tracked, ServerPlayer player,
            MutableObject<ClientboundLevelChunkWithLightPacket> packet, LevelChunk chunk) {
        EntitySectionStorage<Entity> sections = (EntitySectionStorage<Entity>) ((SendEntitiesManagerAccessor) ((SendEntitiesLevelAccessor) this.level)
                .sleep$entityManager()).sleep$sectionStorage();
        ObjectArrayList<Object> found = new ObjectArrayList<>();   // a copy: listeners of the pairing may move entities
        sections.getExistingSectionsInChunk(chunk.getPos().toLong()).forEach(section -> section.getEntities().forEach(entity -> {
            Object t = tracked.get(entity.getId());
            if (t != null) found.add(t);
        }));
        return found;
    }
}
