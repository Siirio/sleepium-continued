package dev.lull.leaks;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

/** Minecraft's and Forge's own leftovers. Fields are found by their type: the built jar runs on SRG names. */
public final class VanillaReleases {
    private VanillaReleases() {}

    /** stacks a client entity shows itself through (ItemStackEntityMixin); ItemStack is compared by identity */
    private static final Map<ItemStack, Boolean> SHOWN = Collections.synchronizedMap(new WeakHashMap<>());

    /** ticks between two looks at the living entities: a last damage source is stale after 40 */
    public static final int DAMAGE_EVERY = 41;

    public static void shownBy(ItemStack stack) {
        SHOWN.put(stack, Boolean.TRUE);
    }

    /** the stacks still pointing at an entity of the level that is gone */
    static void releaseStacks(Level gone) {
        List<ItemStack> stacks;
        synchronized (SHOWN) {
            stacks = new ArrayList<>(SHOWN.keySet());
        }
        for (ItemStack stack : stacks) {
            Entity shown = stack.getEntityRepresentation();
            if (shown != null && shown.level() == gone) stack.setEntityRepresentation(null);
        }
    }

    /** the game's own lazy rule (LivingEntity.getLastDamageSource forgets one older than 40 ticks), asked for */
    static void forgetOldDamage(Iterable<Entity> entities) {
        for (Entity entity : entities) {
            if (entity instanceof LivingEntity living) living.getLastDamageSource();
        }
    }

    /**
     * The criteria triggers are static and keep every listening player's advancements: the players still listed when the
     * server has stopped (fake players are never removed) would keep that server.
     */
    static void stopListening(PlayerList players) {
        for (Field f : fieldsOf(PlayerList.class, Map.class)) {
            if (read(f, players) instanceof Map<?, ?> map) {
                for (Object value : map.values()) {
                    if (value instanceof PlayerAdvancements advancements) advancements.stopListening();
                }
            }
        }
    }

    /** Forge's one shared connection of all fake players keeps the last one's packet listener */
    static void releaseFakeConnection() {
        for (Field shared : fakeConnections()) {
            if (!(read(shared, null) instanceof Connection connection)) continue;
            for (Field listener : fieldsOf(Connection.class, PacketListener.class)) write(listener, connection, null);
        }
    }

    /** the static connections of FakePlayer's nested classes */
    public static List<Field> fakeConnections() {
        List<Field> found = new ArrayList<>();
        for (Class<?> nested : FakePlayer.class.getDeclaredClasses()) {
            for (Field f : fieldsOf(nested, Connection.class)) {
                if (Modifier.isStatic(f.getModifiers())) found.add(f);
            }
        }
        return found;
    }

    /** the declared fields of a class whose type is the given one */
    public static List<Field> fieldsOf(Class<?> owner, Class<?> type) {
        List<Field> found = new ArrayList<>();
        for (Field f : owner.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                found.add(f);
            }
        }
        return found;
    }

    static Object read(Field f, Object holder) {
        try {
            return f.get(holder);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(f.toString(), e);
        }
    }

    static void write(Field f, Object holder, Object value) {
        try {
            f.set(holder, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(f.toString(), e);
        }
    }

    /** one mechanism's failure is logged and does not stop the others or the event */
    static void safely(String name, Runnable release) {
        try {
            release.run();
        } catch (RuntimeException | LinkageError e) {
            LogUtils.getLogger().warn("[sleep/leaks] {} failed", name, e);
        }
    }
}
