package dev.lull.merged.compat.mixin.cataclysm;

import com.google.common.collect.ImmutableList;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.BasaltColumnsFeature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {BasaltColumnsFeature.class},
   priority = 900
)
public abstract class MixinCataclysmBasaltPrecheck {
   @Shadow
   @Final
   private static ImmutableList<Block> CANNOT_PLACE_ON;

   @Shadow
   private static boolean isAirOrLavaOcean(LevelAccessor level, int seaLevel, BlockPos pos) {
      throw new AssertionError();
   }

   @Inject(
      method = {"canPlaceAt"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$vanillaRejectFirst(LevelAccessor level, int seaLevel, MutableBlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      if (CompatConfig.cataclysmBasaltPrecheck) {
         if (!isAirOrLavaOcean(level, seaLevel, pos)) {
            cir.setReturnValue(false);
         } else {
            BlockState below = level.getBlockState(pos.move(Direction.DOWN));
            pos.move(Direction.UP);
            if (below.isAir() || CANNOT_PLACE_ON.contains(below.getBlock())) {
               cir.setReturnValue(false);
            }
         }
      }
   }
}
