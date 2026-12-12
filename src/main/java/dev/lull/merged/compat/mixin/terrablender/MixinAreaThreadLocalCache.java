package dev.lull.merged.compat.mixin.terrablender;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.lull.merged.compat.CompatConfig;
import it.unimi.dsi.fastutil.HashCommon;
import java.util.Arrays;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import terrablender.worldgen.noise.Area;
import terrablender.worldgen.noise.PixelTransformer;

@Mixin(
   value = {Area.class},
   remap = false
)
public abstract class MixinAreaThreadLocalCache {
   @Shadow
   @Final
   private int mask;
   @Unique
   private ThreadLocal<long[]> sleepc$slots;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")},
      require = 0
   )
   private void sleepc$initSlots(PixelTransformer operator, int size, CallbackInfo ci) {
      int length = (this.mask + 1) * 2;
      this.sleepc$slots = ThreadLocal.withInitial(() -> {
         long[] slots = new long[length];
         Arrays.fill(slots, Long.MIN_VALUE);
         return slots;
      });
   }

   @WrapMethod(
      method = {"get"},
      require = 0
   )
   private int sleepc$threadLocalGet(int x, int z, Operation<Integer> original) {
      if (CompatConfig.terrablenderThreadLocalAreaCache && this.sleepc$slots != null) {
         long key = ChunkPos.asLong(x, z);
         int idx = ((int)HashCommon.mix(key) & this.mask) * 2;
         long[] slots = this.sleepc$slots.get();
         if (slots[idx] == key) {
            return (int)slots[idx + 1];
         } else {
            int value = (Integer)original.call(new Object[]{x, z});
            slots[idx] = key;
            slots[idx + 1] = value;
            return value;
         }
      } else {
         return (Integer)original.call(new Object[]{x, z});
      }
   }
}
