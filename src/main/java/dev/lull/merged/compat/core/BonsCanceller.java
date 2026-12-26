package dev.lull.merged.compat.core;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import dev.lull.optsupport.BonsArbiter;

import java.util.List;

/** Takes out the bundled Bons and Furious mixins that a Sleepium patch replaces (the table: BonsArbiter). */
public final class BonsCanceller implements MixinCanceller {
    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return BonsArbiter.cancels(mixinClassName);
    }
}
