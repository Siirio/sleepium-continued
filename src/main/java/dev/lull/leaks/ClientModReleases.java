package dev.lull.leaks;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** The client half of {@link ModReleases}, and the one watch for "the level or the player object changed". */
final class ClientModReleases {
    private ClientModReleases() {}

    private static ClientLevel level;
    private static LocalPlayer player;

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, false, TickEvent.ClientTickEvent.class, ClientModReleases::tick);
        if (ModReleases.wanted("badpackets", "badpackets"))
            bus.addListener(EventPriority.LOWEST, false, ClientPlayerNetworkEvent.LoggingOut.class,
                    e -> ModReleases.safely("badpackets", ClientModReleases::closePacketHandler));
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            levelChanged(mc);
        }
        if (mc.player != player) {
            player = mc.player;
            playerChanged(mc);
        }
    }

    private static void levelChanged(Minecraft mc) {
        ClientLevel now = mc.level;
        Tracked.levelChanged(now);
        // Serene Seasons' renderer mixin keeps the level it last drew snow in
        if (ModReleases.wanted("sereneseasons", "sereneseasons")) ModReleases.safely("sereneseasons", () ->
                StaticRefs.field(mc.levelRenderer.getClass(), "renderSnowAndRain_level").set(mc.levelRenderer, now));
        if (ModReleases.wanted("geckolib", "geckolib")) ModReleases.safely("molang", ClientModReleases::resetMolang);
        if (now == null) return;
        if (ModReleases.wanted("watut", "watut")) ModReleases.safely("watut", () -> {
            Class<?> status = ModReleases.type("com.corosus.watut.PlayerStatusManagerClient");
            Object engine = status.getMethod("getParticleEngine").invoke(null);
            ModReleases.invoke(engine, "setLevel", now);
        });
        if (ModReleases.wanted("twilightforest", "twilightforest")) ModReleases.safely("twilightforest", () -> {
            for (EntityRenderer<?> renderer : mc.getEntityRenderDispatcher().renderers.values()) {
                if (!renderer.getClass().getName().equals("twilightforest.client.renderer.entity.HydraRenderer")) continue;
                Object model = ((LivingEntityRenderer<?, ?>) renderer).getModel();
                StaticRefs.field(model.getClass(), "hydra").set(model, null);
            }
        });
    }

    /** GeckoLib's one parser keeps suppliers that capture the last animated entity and its level */
    private static void resetMolang() throws ReflectiveOperationException {
        Class<?> parser = ModReleases.type("software.bernie.geckolib.core.molang.MolangParser");
        Object molang = parser.getField("INSTANCE").get(null);
        Method set = parser.getMethod("setValue", String.class, DoubleSupplier.class);
        DoubleSupplier zero = () -> 0;
        for (Field query : ModReleases.type("software.bernie.geckolib.core.molang.MolangQueries").getFields())
            set.invoke(molang, query.get(null), zero);
    }

    /** badpackets lets go of its client handler only on a server's disconnect packet */
    private static void closePacketHandler() throws ReflectiveOperationException {
        Object connection = Minecraft.getInstance().getConnection();
        if (connection != null) ModReleases.invoke(ModReleases.invoke(connection, "badpackets_getHandler"), "onDisconnect");
    }

    private static void playerChanged(Minecraft mc) {
        LocalPlayer now = mc.player;
        Tracked.playerChanged(now);
        // EMI 1.1.23 let go of this itself
        if (ModReleases.wanted("emi", "emi") && LeakSwitches.olderThan("emi", "1.1.23")) ModReleases.safely("emi", () ->
                ModReleases.type("dev.emi.emi.runtime.EmiHistory").getMethod("clear").invoke(null));
        if (ModReleases.wanted("blueskies", "blue_skies")) ModReleases.safely("blueskies", () -> blueSkies(mc, now));
        if (now != null && ModReleases.wanted("xaerominimap", "xaerominimap")) ModReleases.safely("xaerominimap", () -> {
            Object session = ModReleases.read(mc.getConnection(), "xaero_minimapSession");
            Object radar = ModReleases.invoke(ModReleases.invoke(session, "getWaypointsManager"), "getRadarSession");
            ModReleases.invoke(ModReleases.invoke(radar, "getStateUpdater"), "setLastRenderViewEntity", new Object[] {null});
        });
    }

    /** its dungeon sound handler and the last ridden entity (a field it adds to the connection) keep the old player */
    private static void blueSkies(Minecraft mc, LocalPlayer now) throws ReflectiveOperationException {
        Class<?> events = ModReleases.type("com.legacy.blue_skies.client.events.SkiesClientEvents");
        Class<?> handler = ModReleases.type("com.legacy.blue_skies.client.audio.ambient.DungeonAmbientSoundHandler");
        for (Constructor<?> constructor : handler.getConstructors()) {
            if (constructor.getParameterCount() == 2)
                StaticRefs.field(events, "dungeonAmbientSoundHandler").set(null, constructor.newInstance(now, mc.getSoundManager()));
        }
        if (mc.getConnection() == null) return;
        var ridden = StaticRefs.field(mc.getConnection().getClass(), "blue_skies$lastRidden");
        Entity last = (Entity) ridden.get(mc.getConnection());
        if (last != null && (now == null || last.isRemoved() || last.level() != now.level())) ridden.set(mc.getConnection(), null);
    }
}
