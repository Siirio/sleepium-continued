package dev.lull.merged.compat.mixin.fwa;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.core.FwaFastQuads;
import dev.lull.merged.compat.core.FwaLod;
import fr.madu59.fwa.Animations;
import fr.madu59.fwa.FancyWorldAnimationsClient;
import fr.madu59.fwa.Animations.Bucket;
import fr.madu59.fwa.anims.Animation;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {FancyWorldAnimationsClient.class},
   remap = false
)
public abstract class MixinFwaLod {
   @WrapOperation(
      method = {"render"},
      at = {@At(
         value = "INVOKE",
         target = "Lfr/madu59/fwa/Animations;entrySet()Ljava/util/Set;"
      )},
      remap = false
   )
   private static Set<Entry<Long, Bucket>> sleepc$skipIdleSections(Animations animations, Operation<Set<Entry<Long, Bucket>>> original) {
      Set<Entry<Long, Bucket>> all = (Set<Entry<Long, Bucket>>)original.call(new Object[]{animations});
      if (!FwaLod.enabled) {
         FwaLod.changed();
         return all;
      } else {
         return FwaLod.activeSections(all);
      }
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      remap = false
   )
   private static void sleepc$frame(AnimationRenderingContext context, CallbackInfo ci) {
      if (!context.isShadow()) {
         FwaLod.beginFrame(context.getCameraPos());
         FwaFastQuads.newFrame();
      }
   }

   @ModifyReturnValue(
      method = {"shouldCancelBlockRendering"},
      at = {@At("RETURN")},
      remap = false
   )
   private static boolean sleepc$bakeFar(boolean cancel, BlockPos pos) {
      if (FwaLod.enabled && cancel) {
         Animation animation = FancyWorldAnimationsClient.animations.getAt(pos);
         return animation == null || !animation.hasInfiniteAnimation() || !FwaLod.meshDecision((FwaLod.State)animation, pos);
      } else {
         return cancel;
      }
   }

   @ModifyReturnValue(
      method = {"shouldCancelBlockEntityRendering"},
      at = {@At("RETURN")},
      remap = false
   )
   private static boolean sleepc$showFarBlockEntity(boolean cancel, BlockPos pos) {
      if (FwaLod.enabled && cancel) {
         Animation animation = FancyWorldAnimationsClient.animations.getAt(pos);
         return animation == null || ((FwaLod.State)animation).sleepc$lodState() != 2;
      } else {
         return cancel;
      }
   }

   @Inject(
      method = {"renderAnimation"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private static void sleepc$skipBaked(Animation animation, AnimationRenderingContext context, CallbackInfo ci) {
      if (FwaLod.enabled && animation.hasInfiniteAnimation() && FwaLod.skipRender((FwaLod.State)animation, animation.getPos(), animation.getBoundingBox())) {
         ci.cancel();
      }
   }
}
