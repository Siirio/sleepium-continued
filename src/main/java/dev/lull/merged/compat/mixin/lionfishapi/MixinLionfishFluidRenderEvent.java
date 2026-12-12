package dev.lull.merged.compat.mixin.lionfishapi;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.LionfishFluidRenderGate;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ItemBlockRenderTypes.class},
   priority = 1500
)
public abstract class MixinLionfishFluidRenderEvent {
   @TargetHandler(
      mixin = "com.github.L_Ender.lionfishapi.mixin.client.ItemBlockRenderTypesMixin",
      name = "lionfish_getFluidRenderLayer"
   )
   @WrapMethod(
      method = {"@MixinSquared:Handler"},
      require = 0
   )
   private static void sleepc$skipIdleFluidRenderEvent(FluidState fluidState, CallbackInfoReturnable<RenderType> cir, Operation<Void> original) {
      if (!CompatConfig.lionfishapiSkipIdleFluidRenderEvent || LionfishFluidRenderGate.hasListeners()) {
         original.call(new Object[]{fluidState, cir});
      }
   }
}
