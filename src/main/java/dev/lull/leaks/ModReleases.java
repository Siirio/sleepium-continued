package dev.lull.leaks;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.ListenerList;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * AllTheLeaks-class releases (MIT, NOTICE.md) that need more than "let this static field go", rewritten against the
 * mods' classes by name. A fix that cannot find what it names (another version of the mod) is logged once and left.
 */
public final class ModReleases {
    private ModReleases() {}

    /** these revive the dead player's capabilities in their clone handler and never invalidate them again */
    private static final List<String> REVIVES_CAPS = List.of("curios", "forbidden_arcanus", "occultism", "toolbelt",
            "travelersbackpack");
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    static void register(IEventBus bus) {
        if (LeakSwitches.fix("clonecaps") && REVIVES_CAPS.stream().anyMatch(LeakSwitches::installed)) {
            // LOWEST: every handler that reads the old player's capabilities has run
            bus.addListener(EventPriority.LOWEST, false, PlayerEvent.Clone.class, e -> e.getOriginal().invalidateCaps());
        }
        if (wanted("architectury", "architectury"))
            bus.addListener(EventPriority.LOWEST, false, PlayerEvent.Clone.class,
                    e -> safely("architectury", () -> moveReceivables(e.getOriginal(), e.getEntity())));
        if (wanted("gtceu", "gtceu") || wanted("productivebees", "productivebees"))
            bus.addListener(EventPriority.LOWEST, false, LevelEvent.Unload.class, ModReleases::levelUnload);
        if (wanted("pneumaticcraft", "pneumaticcraft"))
            bus.addListener(EventPriority.LOWEST, false, EntityLeaveLevelEvent.class, ModReleases::droneLeft);
        if (wanted("ars_nouveau", "ars_nouveau"))
            bus.addListener(EventPriority.NORMAL, false, ServerStoppedEvent.class, e -> safely("ars_nouveau", ModReleases::fakePlayer));
        if (wanted("crashutilities", "crashutilities"))
            bus.addListener(EventPriority.NORMAL, false, ServerStoppedEvent.class, e -> stopTimer());
        if (wanted("ironsspellbooks", "irons_spellbooks"))
            bus.addListener(EventPriority.LOWEST, false, PlayerEvent.Clone.class,
                    e -> safely("ironsspellbooks", () -> syncedData(e.getEntity())));
        // Forge 47.4.16's event bus does this itself
        if (wanted("listenercache", "forge") && LeakSwitches.olderThan("forge", "47.4.16"))
            bus.addListener(EventPriority.LOWEST, false, ServerStoppedEvent.class,
                    e -> safely("listenercache", ModReleases::rebuildListeners));
        if (FMLEnvironment.dist.isClient()) ClientModReleases.register(bus);
    }

    private static Timer timer;

    /** CrashTimerMixin: the chunk cleaner's timer holds the world it started with and is never cancelled */
    public static synchronized void timer(Timer started) {
        timer = started;
    }

    private static synchronized void stopTimer() {
        if (timer != null) timer.cancel();
        timer = null;
    }

    /** the connection all of Ars Nouveau's fake players share keeps the last one's packet listener */
    private static void fakePlayer() throws ReflectiveOperationException {
        Class<?> player = type("com.hollingsworth.arsnouveau.api.ANFakePlayer");
        Object connection = StaticRefs.field(player, "NETWORK_MANAGER").get(null);
        for (Field listener : VanillaReleases.fieldsOf(Connection.class, PacketListener.class))
            VanillaReleases.write(listener, connection, null);
    }

    static boolean wanted(String name, String mod) {
        return LeakSwitches.fix(name) && LeakSwitches.installed(mod);
    }

    private static void levelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (wanted("gtceu", "gtceu")) safely("gtceu", () -> {
            Object generator = level.getChunkSource().getGenerator();
            Object cache = read(read(generator, "gtceu$orePlacer"), "oreGenCache");
            for (Field field : cache.getClass().getDeclaredFields()) {
                if (field.getType().getName().endsWith(".cache.Cache")) invoke(read(cache, field.getName()), "invalidateAll");
            }
        });
        if (wanted("productivebees", "productivebees")) safely("productivebees", () -> {
            Class<?> amber = type("cy.jdkdigital.productivebees.common.block.entity.AmberBlockEntity");
            Map<?, ?> cached = (Map<?, ?>) StaticRefs.field(amber, "cachedEntities").get(null);
            cached.values().removeIf(entity -> ((Entity) entity).level() == level);
        });
    }

    /** a drone registers itself on the event bus and stays there after it leaves the world */
    private static void droneLeft(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()
                && event.getEntity().getClass().getName().equals("me.desht.pneumaticcraft.common.entity.drone.DroneEntity"))
            MinecraftForge.EVENT_BUS.unregister(event.getEntity());
    }

    /** the channels a client can receive are kept per player object; a respawn makes a new one and leaves the old */
    @SuppressWarnings("unchecked")
    private static void moveReceivables(Player original, Player replacement) throws ReflectiveOperationException {
        Class<?> manager = type("dev.architectury.networking.forge.NetworkManagerImpl");
        Object map = StaticRefs.field(manager, "clientReceivables").get(null);
        Method removeAll = Method.of(map, "removeAll", 1);
        Collection<Object> channels = (Collection<Object>) removeAll.call(original);
        if (channels.isEmpty()) return;
        // the key hashes by entity id, and the respawned player takes the old one's id only after this event
        int id = replacement.getId();
        replacement.setId(original.getId());
        try {
            Method.of(map, "putAll", 2).call(replacement, channels);
        } finally {
            replacement.setId(id);
        }
    }

    /** Iron's Spellbooks copies the old player's synced data to the new one, still pointing at the old one */
    private static void syncedData(Player player) throws ReflectiveOperationException {
        Class<?> data = type("io.redspace.ironsspellbooks.api.magic.MagicData");
        Object magic = data.getMethod("getPlayerMagicData", LivingEntity.class).invoke(null, player);
        Object synced = invoke(magic, "getSyncedData");
        StaticRefs.field(synced.getClass(), "livingEntity").set(synced, player);
    }

    /**
     * Each event's cached listener array holds what has been unregistered until that event is posted again, which a
     * stopped server's events never are. Asking for the listeners rebuilds the cache.
     */
    private static void rebuildListeners() throws ReflectiveOperationException {
        List<?> lists = (List<?>) StaticRefs.field(ListenerList.class, "allLists").get(null);
        for (Object list : new ArrayList<>(lists)) {
            Object[] buses = (Object[]) read(list, "lists");
            for (int bus = 0; bus < buses.length; bus++) ((ListenerList) list).getListeners(bus);
        }
    }

    static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(name, true, ModReleases.class.getClassLoader());
    }

    static Object read(Object holder, String field) throws ReflectiveOperationException {
        return StaticRefs.field(holder.getClass(), field).get(holder);
    }

    static Object invoke(Object holder, String method, Object... arguments) throws ReflectiveOperationException {
        return Method.of(holder, method, arguments.length).call(arguments);
    }

    /** a method found by name and argument count, for a class that is not on the compile path */
    record Method(Object holder, java.lang.reflect.Method method) {
        static Method of(Object holder, String name, int arguments) throws NoSuchMethodException {
            for (Class<?> c = holder.getClass(); c != null; c = c.getSuperclass()) {
                for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals(name) && m.getParameterCount() == arguments && !m.isBridge()) {
                        m.setAccessible(true);
                        return new Method(holder, m);
                    }
                }
            }
            throw new NoSuchMethodException(holder.getClass().getName() + "." + name + "/" + arguments);
        }

        Object call(Object... arguments) throws ReflectiveOperationException {
            return method.invoke(holder, arguments);
        }
    }

    interface Release {
        void run() throws ReflectiveOperationException;
    }

    static void safely(String name, Release release) {
        if (FAILED.contains(name)) return;
        try {
            release.run();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            FAILED.add(name);
            LogUtils.getLogger().warn("[sleep/leaks] {}: left alone", name, e);
        }
    }
}
