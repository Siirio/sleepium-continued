package dev.lull.opt;

import dev.lull.merged.alternatecurrent.WireOwner;
import dev.lull.merged.alternatecurrent.wire.WireHandler;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** AlternateCurrentWireMixin's per-level state. */
@Mixin(ServerLevel.class)
public abstract class AlternateCurrentLevelMixin implements WireOwner {
    @Unique private WireHandler sleep$wireHandler;

    @Override
    public WireHandler sleep$wires() {
        if (sleep$wireHandler == null) sleep$wireHandler = new WireHandler((ServerLevel) (Object) this);
        return sleep$wireHandler;
    }
}
