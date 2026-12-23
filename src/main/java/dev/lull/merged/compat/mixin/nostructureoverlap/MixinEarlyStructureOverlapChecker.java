package dev.lull.merged.compat.mixin.nostructureoverlap;

import com.garakrral.nostructureoverlap.util.EarlyStructureOverlapChecker;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PatchLog;
import dev.lull.merged.compat.core.StructureOverlapIndex;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the structure collision test walks every structure ever placed; with a cell index it only reads the nearby ones, same boolean */
@Mixin(
   value = {EarlyStructureOverlapChecker.class},
   remap = false
)
public abstract class MixinEarlyStructureOverlapChecker {
   @Inject(method = {"has3DCollision"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private static void sleepc$indexed(ChunkPos chunkPos, int approxY, String structureId, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.nostructureoverlapIndexPlaced) {
         PatchLog.applied("nostructureoverlap.indexPlacedStructures", "structure collision test reads only nearby placed structures");
         cir.setReturnValue(StructureOverlapIndex.collides(chunkPos.getMinBlockX(), approxY, chunkPos.getMinBlockZ(), structureId));
      }
   }

   @Inject(method = {"registerStructure"}, at = {@At("HEAD")}, require = 0)
   private static void sleepc$register(ChunkPos chunkPos, int approxY, String structureId, CallbackInfo ci) {
      StructureOverlapIndex.add(chunkPos.getMinBlockX(), approxY, chunkPos.getMinBlockZ(), structureId);
   }

   @Inject(method = {"clearCache"}, at = {@At("HEAD")}, require = 0)
   private static void sleepc$clear(CallbackInfo ci) {
      StructureOverlapIndex.clear();
   }
}
