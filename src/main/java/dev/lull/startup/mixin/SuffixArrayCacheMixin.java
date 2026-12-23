package dev.lull.startup.mixin;

import dev.lull.optsupport.SearchIndexCache;
import dev.lull.startup.StartupMarks;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.searchtree.SuffixArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SuffixArray.generate() (EMI's search bake, the creative search) sorts the same strings at every start: its result is a
 * pure function of the characters added, so the sorted order is kept on disk under a hash of them (SearchIndexCache) and
 * read back instead of sorted. With -Dlab.startup.searchcache.verify=true the sort runs as well and every value is compared.
 */
@Mixin(SuffixArray.class)
public abstract class SuffixArrayCacheMixin {
    @Shadow private IntList chars;
    @Shadow private IntList wordStarts;
    @Shadow private IntList suffixToT;
    @Shadow private IntList offsets;
    @Shadow private int maxStringLength;

    @Unique private SearchIndexCache.Plan sleep$plan;
    @Unique private IntList sleep$unsortedToT, sleep$unsortedOffsets;
    @Unique private boolean sleep$sorted;

    @Inject(method = "generate", at = @At("HEAD"), cancellable = true)
    private void sleep$lookup(CallbackInfo ci) {
        if (sleep$sorted) return;   // a second sort works on the lists the first one left: its own result, never kept
        sleep$sorted = true;
        SearchIndexCache.Plan plan = SearchIndexCache.begin(chars, wordStarts, suffixToT, offsets, maxStringLength);
        if (plan == null) return;
        if (plan.stored == null) {
            sleep$plan = plan;   // the sort runs, then RETURN keeps it
            return;
        }
        if (SearchIndexCache.verifying()) {
            sleep$plan = plan;   // both run; RETURN compares
            sleep$unsortedToT = suffixToT;
            sleep$unsortedOffsets = offsets;
            return;
        }
        long began = System.nanoTime();
        IntArrayList toT = new IntArrayList(suffixToT.size());
        IntArrayList off = new IntArrayList(offsets.size());
        SearchIndexCache.apply(plan.stored, suffixToT, offsets, toT, off);
        suffixToT = toT;
        offsets = off;
        SearchIndexCache.HITS.incrementAndGet();
        SearchIndexCache.log(plan, "read from the cache instead of sorted, " + (System.nanoTime() - began) / 1_000_000L + " ms to restore");
        ci.cancel();
    }

    @Inject(method = "generate", at = @At("RETURN"))
    private void sleep$keep(CallbackInfo ci) {
        SearchIndexCache.Plan plan = sleep$plan;
        if (plan == null) return;
        sleep$plan = null;
        if (plan.stored == null) {
            SearchIndexCache.MISSES.incrementAndGet();
            SearchIndexCache.store(plan, wordStarts, suffixToT, offsets);
            SearchIndexCache.log(plan, "sorted, order kept for the next start");
        } else if (SearchIndexCache.same(plan, sleep$unsortedToT, sleep$unsortedOffsets, suffixToT, offsets)) {
            SearchIndexCache.HITS.incrementAndGet();
            SearchIndexCache.log(plan, "verified: the stored order equals the sort's, value for value");
        } else {
            SearchIndexCache.MISMATCHES.incrementAndGet();
            SearchIndexCache.log(plan, "VERIFY FAILED: the stored order differs from the sort's; the sort's result stands");
        }
        sleep$unsortedToT = null;
        sleep$unsortedOffsets = null;
    }
}
