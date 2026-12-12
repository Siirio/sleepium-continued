package dev.lull.merged.alternatecurrent;

import dev.lull.merged.alternatecurrent.wire.WireHandler;

/** a server level's wire handler (AlternateCurrentLevelMixin) */
public interface WireOwner {
    WireHandler sleep$wires();
}
