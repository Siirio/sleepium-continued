package dev.lull.leaks;

import dev.lull.leaks.ReleaseRules.When;
import dev.lull.optsupport.sleep.EntitySleep;
import dev.lull.optsupport.sleep.SleepEngine;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Lets go of what would keep a left level, an old player or a stopped server in memory: AllTheLeaks-class fixes
 * (reimplemented) and Sleepium's own static roots. Releases run after other listeners (LOWEST), which may still read.
 */
public final class LeakFixes {
    private LeakFixes() {}

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, false, LevelEvent.Unload.class, LeakFixes::levelUnload);
        bus.addListener(EventPriority.LOWEST, false, ServerStoppedEvent.class, LeakFixes::serverStopped);
        bus.addListener(EventPriority.LOWEST, false, PlayerEvent.Clone.class,
                e -> ReleaseRules.run(When.SERVER_CLONE, e.getOriginal()));
        bus.addListener(EventPriority.LOWEST, false, PlayerEvent.PlayerLoggedOutEvent.class,
                e -> ReleaseRules.run(When.SERVER_LOGOUT, e.getEntity()));
        bus.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, LeakFixes::serverTick);
        ModReleases.register(bus);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientReleases.register(bus);   // client classes load only there
    }

    private static void levelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ReleaseRules.run(When.SERVER_UNLOAD, level);
            if (LeakSwitches.on("ownentitysleep") && EntitySleep.ON)
                VanillaReleases.safely("ownentitysleep", () -> EntitySleep.release(false, level));
            if (LeakSwitches.on("ownblocksleep") && SleepEngine.ON)
                VanillaReleases.safely("ownblocksleep", () -> SleepEngine.release(level));
        } else if (FMLEnvironment.dist == Dist.CLIENT && event.getLevel().isClientSide()) {
            ClientLevels.gone(event.getLevel());
        }
    }

    /** keeps ClientLevel out of this class's own code, which a dedicated server loads */
    private static final class ClientLevels {
        static void gone(LevelAccessor level) {
            if (level instanceof net.minecraft.client.multiplayer.ClientLevel client) ClientReleases.levelGone(client);
        }
    }

    private static void serverStopped(ServerStoppedEvent event) {
        MinecraftServer server = event.getServer();
        if (LeakSwitches.fix("advancements"))
            VanillaReleases.safely("advancements", () -> VanillaReleases.stopListening(server.getPlayerList()));
        if (LeakSwitches.fix("fakeconnection"))
            VanillaReleases.safely("fakeconnection", VanillaReleases::releaseFakeConnection);
        ReleaseRules.run(When.SERVER_STOPPED, null);
        if (LeakSwitches.on("ownentitysleep") && EntitySleep.ON)
            VanillaReleases.safely("ownentitysleep", () -> EntitySleep.release(false, null));
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % VanillaReleases.DAMAGE_EVERY != 0) return;
        if (!LeakSwitches.fix("lastdamage")) return;
        VanillaReleases.safely("lastdamage", () -> {
            for (ServerLevel level : event.getServer().getAllLevels()) VanillaReleases.forgetOldDamage(level.getAllEntities());
        });
    }
}
