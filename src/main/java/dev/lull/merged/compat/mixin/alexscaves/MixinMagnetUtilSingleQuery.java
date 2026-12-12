package dev.lull.merged.compat.mixin.alexscaves;

import com.github.alexmodguy.alexscaves.server.block.poi.ACPOIRegistry;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.lull.merged.compat.CompatConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {MagnetUtil.class},
   remap = false
)
public abstract class MixinMagnetUtilSingleQuery {
   @WrapOperation(
      method = {"tickMagnetism"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/github/alexmodguy/alexscaves/server/entity/util/MagnetUtil;getNearbyAttractingMagnets(Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerLevel;I)Ljava/util/stream/Stream;"
      )},
      require = 0
   )
   private static Stream<BlockPos> sleepc$queryBothMagnetKinds(
      BlockPos pos, ServerLevel level, int range, Operation<Stream<BlockPos>> original, @Share("sleepc$repelling") LocalRef<List<BlockPos>> repelling
   ) {
      if (!CompatConfig.alexscavesSingleMagnetQuery) {
         return (Stream<BlockPos>)original.call(new Object[]{pos, level, range});
      } else {
         ResourceKey<PoiType> attractKey = ACPOIRegistry.ATTRACTING_MAGNETS.getKey();
         ResourceKey<PoiType> repelKey = ACPOIRegistry.REPELLING_MAGNETS.getKey();
         List<BlockPos> attracting = new ArrayList<>();
         List<BlockPos> repels = new ArrayList<>();
         level.getPoiManager()
            .getInRange(type -> type.is(attractKey) || type.is(repelKey), pos, range, Occupancy.ANY)
            .forEach(record -> sleepc$sort(record, attractKey, attracting, repels));
         repelling.set(repels);
         return attracting.stream();
      }
   }

   @WrapOperation(
      method = {"tickMagnetism"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/github/alexmodguy/alexscaves/server/entity/util/MagnetUtil;getNearbyRepellingMagnets(Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerLevel;I)Ljava/util/stream/Stream;"
      )},
      require = 0
   )
   private static Stream<BlockPos> sleepc$reuseRepellingMagnets(
      BlockPos pos, ServerLevel level, int range, Operation<Stream<BlockPos>> original, @Share("sleepc$repelling") LocalRef<List<BlockPos>> repelling
   ) {
      List<BlockPos> repels = (List<BlockPos>)repelling.get();
      return repels != null ? repels.stream() : (Stream)original.call(new Object[]{pos, level, range});
   }

   private static void sleepc$sort(PoiRecord record, ResourceKey<PoiType> attractKey, List<BlockPos> attracting, List<BlockPos> repels) {
      (record.getPoiType().is(attractKey) ? attracting : repels).add(record.getPos());
   }
}
