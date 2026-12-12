package dev.lull.merged.compat.mixin.citadel;

import com.github.alexthe666.citadel.server.entity.pathfinding.raycoms.pathjobs.AbstractPathJob;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {AbstractPathJob.class},
   remap = false
)
public interface CitadelPathJobAccess {
   @Accessor("entity")
   WeakReference<LivingEntity> sleepc$entity();
}
