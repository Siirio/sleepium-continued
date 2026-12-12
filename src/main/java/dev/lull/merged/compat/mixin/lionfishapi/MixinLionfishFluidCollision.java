package dev.lull.merged.compat.mixin.lionfishapi;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.LionfishFluidWalk;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(
   value = {Entity.class},
   priority = 1500
)
public abstract class MixinLionfishFluidCollision {
   @TargetHandler(
      mixin = "com.github.L_Ender.lionfishapi.mixin.EntityMixin",
      name = "fluidCollision"
   )
   @WrapMethod(
      method = {"@MixinSquared:Handler"},
      require = 0
   )
   private Vec3 sleepc$leanFluidCollision(Vec3 original, Operation<Vec3> operation) {
      return !CompatConfig.lionfishapiLeanFluidCollision ? (Vec3)operation.call(new Object[]{original}) : LionfishFluidWalk.collide((Entity)(Object)this, original);
   }
}
