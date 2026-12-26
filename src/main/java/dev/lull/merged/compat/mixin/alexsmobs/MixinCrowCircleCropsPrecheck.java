package dev.lull.merged.compat.mixin.alexsmobs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.github.alexthe666.alexsmobs.entity.ai.CrowAICircleCrops;
import com.github.alexthe666.alexsmobs.misc.AMTagRegistry;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.SectionPrecheck;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {MoveToBlockGoal.class}, priority = 1100)
public abstract class MixinCrowCircleCropsPrecheck {
   @Shadow
   @Final
   protected PathfinderMob mob;
   @Shadow
   @Final
   private int searchRange;
   @Shadow
   @Final
   private int verticalSearchRange;
   @Shadow
   protected int verticalSearchStart;

   @WrapMethod(
      method = {"findNearestBlock"},
      require = 0
   )
   private boolean sleepc$skipEmptyCropScan(Operation<Boolean> original) {
      if (CompatConfig.alexsmobsCrowScanPrecheck && (Object)this instanceof CrowAICircleCrops) {
         BlockPos pos = this.mob.blockPosition();
         int horizontal = this.searchRange - 1;
         int vertical = Math.max(this.verticalSearchRange, Math.abs(this.verticalSearchStart));
         if (!SectionPrecheck.mayContain(
            this.mob.level(),
            pos.getX() - horizontal,
            pos.getY() - 1 - vertical,
            pos.getZ() - horizontal,
            pos.getX() + horizontal,
            pos.getY() - 1 + vertical,
            pos.getZ() + horizontal,
            state -> state.is(AMTagRegistry.CROW_FOODBLOCKS)
         )) {
            return false;
         }
      }

      return original.call();
   }
}
