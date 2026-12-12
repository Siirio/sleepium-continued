package dev.lull.merged.compat.mixin.lithostitched;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.LithostitchedShuffleCache;
import dev.worldgen.lithostitched.worldgen.poolelement.DelegatingPoolElement;
import dev.worldgen.lithostitched.worldgen.structure.LithostitchedTemplates;
import dev.worldgen.lithostitched.worldgen.structure.LithostitchedTemplates.WeightedEntry;
import it.unimi.dsi.fastutil.ints.IntArrays;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {LithostitchedTemplates.class},
   remap = false
)
public abstract class MixinLithostitchedTemplates {
   @Shadow
   @Final
   protected List<WeightedEntry> entries;
   @Unique
   private LithostitchedShuffleCache sleepc$cache;

   @Inject(
      method = {"shuffle"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$fastShuffle(RandomSource random, CallbackInfoReturnable<List<StructurePoolElement>> cir) {
      if (CompatConfig.lithostitchedFastTemplateShuffle) {
         int size = this.entries.size();
         if (size == 0) {
            cir.setReturnValue(List.of());
         } else {
            LithostitchedShuffleCache cache = this.sleepc$cache;
            if (cache == null || cache.elements.length != size) {
               cache = this.sleepc$buildCache(size);
               this.sleepc$cache = cache;
            }

            double[] keys = new double[size];
            int[] order = new int[size];

            for (int i = 0; i < size; order[i] = i++) {
               keys[i] = -Math.pow(random.nextFloat(), cache.exponent[i]) + cache.bias[i];
            }

            sleepc$sortStable(order, keys, size);
            StructurePoolElement[] shuffled = new StructurePoolElement[size];

            for (int i = 0; i < size; i++) {
               shuffled[i] = cache.elements[order[i]];
            }

            cir.setReturnValue(Arrays.asList(shuffled));
         }
      }
   }

   @Unique
   private LithostitchedShuffleCache sleepc$buildCache(int size) {
      StructurePoolElement[] elements = new StructurePoolElement[size];
      double[] exponent = new double[size];
      double[] bias = new double[size];

      for (int i = 0; i < size; i++) {
         WeightedEntry entry = this.entries.get(i);
         StructurePoolElement element = entry.getElement();
         elements[i] = element;
         exponent[i] = 1.0F / ((LithostitchedWeightedEntryAccessor)(Object)entry).sleepc$weight();
         bias[i] = element instanceof DelegatingPoolElement delegating && delegating.prioritized() ? -2 : 0;
      }

      return new LithostitchedShuffleCache(elements, exponent, bias);
   }

   @Unique
   private static void sleepc$sortStable(int[] order, double[] keys, int size) {
      if (size > 64) {
         IntArrays.stableSort(order, (left, right) -> Double.compare(keys[left], keys[right]));
      } else {
         for (int i = 1; i < size; i++) {
            int current = order[i];
            double key = keys[current];
            int low = 0;
            int high = i;

            while (low < high) {
               int mid = low + high >>> 1;
               if (Double.compare(keys[order[mid]], key) <= 0) {
                  low = mid + 1;
               } else {
                  high = mid;
               }
            }

            System.arraycopy(order, low, order, low + 1, i - low);
            order[low] = current;
         }
      }
   }
}
