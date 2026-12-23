package dev.lull.merged.compat.mixin.punchy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.MissingClassMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import punchy.compat.BetterCombatCompat;

/**
 * Punchy asks for Better Combat's client class by name every client tick. Where that class does not exist each ask
 * searches the loaders and builds a new exception, which Punchy's own catch drops. The set of classes does not change
 * while the game runs, so the first failure is thrown again.
 */
@Mixin(value = {BetterCombatCompat.class}, remap = false)
public abstract class MixinPunchyMissingClientClass {
   @Unique
   private static final MissingClassMemo sleepc$clientClass = new MissingClassMemo();

   @WrapOperation(
      method = {"applyVanillaItemDisplay"},
      at = @At(value = "INVOKE", target = "Ljava/lang/Class;forName(Ljava/lang/String;)Ljava/lang/Class;"),
      require = 0
   )
   private static Class<?> sleepc$forName(String name, Operation<Class<?>> original) throws ClassNotFoundException {
      if (!CompatConfig.punchyMemoMissingClientClass) {
         return original.call(name);
      }

      return sleepc$clientClass.find(name, asked -> original.call(asked));
   }
}
