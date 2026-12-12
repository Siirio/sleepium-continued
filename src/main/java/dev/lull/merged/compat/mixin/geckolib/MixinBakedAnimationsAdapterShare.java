package dev.lull.merged.compat.mixin.geckolib;

import com.eliotlash.mclib.math.Constant;
import com.eliotlash.mclib.math.IValue;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.GeckoShare;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.molang.expressions.MolangValue;
import software.bernie.geckolib.loading.json.typeadapter.BakedAnimationsAdapter;

@Mixin(
   value = {BakedAnimationsAdapter.class},
   remap = false
)
public abstract class MixinBakedAnimationsAdapterShare {
   @ModifyExpressionValue(
      method = {"buildKeyframeStack"},
      at = {@At(
         value = "INVOKE",
         target = "Lsoftware/bernie/geckolib/core/molang/MolangParser;parseJson(Lcom/google/gson/JsonElement;)Lsoftware/bernie/geckolib/core/molang/expressions/MolangValue;"
      )},
      require = 0
   )
   private MolangValue sleepc$shareValue(MolangValue made) {
      return CompatConfig.geckolibShareAnimationData ? GeckoShare.value(made) : made;
   }

   @ModifyExpressionValue(
      method = {"buildKeyframeStack"},
      at = {@At(
         value = "NEW",
         target = "com/eliotlash/mclib/math/Constant"
      )},
      require = 0
   )
   private Constant sleepc$shareConstant(Constant made) {
      return CompatConfig.geckolibShareAnimationData ? GeckoShare.constant(made) : made;
   }

   @ModifyExpressionValue(
      method = {"buildKeyframeStack"},
      at = {@At(
         value = "NEW",
         target = "software/bernie/geckolib/core/keyframe/Keyframe"
      )},
      require = 0
   )
   private Keyframe<IValue> sleepc$shareKeyframe(Keyframe<IValue> made) {
      return CompatConfig.geckolibShareAnimationData ? GeckoShare.keyframe(made) : made;
   }
}
