package dev.lull.merged.compat.core;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** When the render-fix counts are reset and logged. Client only; registered from Compat.init. */
public final class RenderFixLog {
    private RenderFixLog() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional event) -> RenderFixStats.reset());
        modBus.addListener((ModelEvent.BakingCompleted event) -> RenderFixStats.log("models loaded"));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> RenderFixStats.log("world joined"));
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> RenderFixStats.log("world left"));
    }
}
