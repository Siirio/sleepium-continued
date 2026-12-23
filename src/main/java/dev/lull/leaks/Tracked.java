package dev.lull.leaks;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * Objects of mods that keep a level, a player or an entity of one and have no list of their own (TrackedInstanceMixin
 * remembers them). When the client's level or player object changes, each is moved to the new one or lets the old go.
 * AllTheLeaks-class (MIT, NOTICE.md), rewritten by field name so no mod is needed on the compile path.
 */
public final class Tracked {
    private Tracked() {}

    private static final Queue REMEMBERED = new Queue();

    /** what one class needs; subject: the new level or the new player object */
    private enum Change { LEVEL, PLAYER }

    private record Fix(String name, String mod, Change on, Action action) {}

    private interface Action {
        void apply(Object instance, Object subject) throws ReflectiveOperationException;
    }

    private static final Map<String, Fix> FIXES = Map.ofEntries(
            level("com.github.alexthe666.citadel.client.model.ModelAnimator", "citadel", "citadel",
                    (o, to) -> rehome(o, "entity", (ClientLevel) to, false)),
            level("org.cyclops.cyclopscore.client.model.DelegatingDynamicItemAndBlockModel", "cyclopscore", "cyclopscore",
                    (o, to) -> {
                        if (to != null) write(o, "world", to);
                    }),
            level("fzzyhmstrs.emi_loot.util.stack.EntityEmiStack", "emiloot", "emi_loot",
                    (o, to) -> rehome(o, "entity", (ClientLevel) to, true)),
            level("me.cominixo.betterf3.modules.LocationModule", "betterf3", "betterf3",
                    (o, to) -> write(o, "chunkFuture", null)),
            level("jeresources.util.MobTableBuilder", "jeresources", "jeresources", (o, to) -> {
                if (to != null) write(o, "level", to);
            }),
            level("jeresources.entry.MobEntry", "jeresources", "jeresources", (o, to) -> write(o, "entity", null)),
            level("jeresources.entry.AbstractVillagerEntry", "jeresources", "jeresources", (o, to) -> write(o, "entity", null)),
            level("me.desht.pneumaticcraft.common.block.entity.ProgrammableControllerBlockEntity", "pneumaticcraft",
                    "pneumaticcraft", Tracked::unregisterGone),
            level("me.desht.pneumaticcraft.common.block.entity.AerialInterfaceBlockEntity", "pneumaticcraft", "pneumaticcraft",
                    Tracked::unregisterGone),
            level("de.maxhenkel.easyvillagers.blocks.tileentity.render.ConverterRenderer", "easyvillagers",
                    "easy_villagers", (o, to) -> forget(o, "zombie", "zombieVillager", "zombieRenderer", "zombieVillagerRenderer")),
            level("de.maxhenkel.easyvillagers.blocks.tileentity.render.IronFarmRenderer", "easyvillagers",
                    "easy_villagers", (o, to) -> forget(o, "zombie", "ironGolem", "zombieRenderer", "ironGolemRenderer")),
            player("mezz.jei.gui.recipes.RecipeTransferButton", "jei", "jei", (o, to) -> {
                if (to != null) ModReleases.invoke(o, "update", ((LocalPlayer) to).containerMenu, to);
            }),
            player("mezz.jei.gui.recipes.layouts.LazySortedRecipeLayoutList", "jei", "jei", (o, to) -> {
                if (to == null) return;
                write(o, "player", to);
                write(o, "container", ((LocalPlayer) to).containerMenu);
            }),
            player("com.lowdragmc.lowdraglib.gui.modular.ModularUI", "ldlib", "ldlib", (o, to) -> {
                if (to != null) write(o, "entityPlayer", to);
            }));

    private static Map.Entry<String, Fix> level(String type, String name, String mod, Action action) {
        return Map.entry(type, new Fix(name, mod, Change.LEVEL, action));
    }

    private static Map.Entry<String, Fix> player(String type, String name, String mod, Action action) {
        return Map.entry(type, new Fix(name, mod, Change.PLAYER, action));
    }

    public static void remember(Object instance) {
        REMEMBERED.add(new WeakReference<>(instance));
    }

    static void levelChanged(ClientLevel level) {
        changed(Change.LEVEL, level);
    }

    static void playerChanged(LocalPlayer player) {
        changed(Change.PLAYER, player);
    }

    private static void changed(Change change, Object subject) {
        for (Object instance : REMEMBERED.alive()) {
            Fix fix = fixOf(instance.getClass());
            if (fix == null || fix.on() != change || !ModReleases.wanted(fix.name(), fix.mod())) continue;
            ModReleases.safely(fix.name() + ":" + instance.getClass().getSimpleName(), () -> fix.action().apply(instance, subject));
        }
    }

    private static Fix fixOf(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            Fix fix = FIXES.get(c.getName());
            if (fix != null) return fix;
        }
        return null;
    }

    private static void write(Object holder, String field, Object value) throws ReflectiveOperationException {
        StaticRefs.field(holder.getClass(), field).set(holder, value);
    }

    /** made again by the renderer when it next draws */
    private static void forget(Object holder, String... fields) throws ReflectiveOperationException {
        for (String field : fields) write(holder, field, null);
    }

    /** an entity kept for drawing: the same kind made in the new level, with its saved data if the look depends on it */
    private static void rehome(Object holder, String name, ClientLevel to, boolean releaseWithoutLevel)
            throws ReflectiveOperationException {
        Field field = StaticRefs.field(holder.getClass(), name);
        if (!(field.get(holder) instanceof Entity old) || old.level() == to) return;
        if (to == null) {
            if (releaseWithoutLevel) field.set(holder, null);
            return;
        }
        Entity made = old.getType().create(to);
        if (made == null) return;
        made.load(old.saveWithoutId(new CompoundTag()));
        field.set(holder, made);
    }

    /** a client block entity of the world that was left, still a listener of the event bus */
    private static void unregisterGone(Object blockEntity, Object level) throws ReflectiveOperationException {
        Object in = ((BlockEntity) blockEntity).getLevel();
        if (in instanceof ClientLevel && in != level) MinecraftForge.EVENT_BUS.unregister(blockEntity);
    }

    /** weak references without equals: several of these classes compare by value */
    private static final class Queue extends ConcurrentLinkedQueue<WeakReference<Object>> {
        List<Object> alive() {
            List<Object> found = new ArrayList<>();
            removeIf(reference -> {
                Object instance = reference.get();
                if (instance != null) found.add(instance);
                return instance == null;
            });
            return found;
        }
    }
}
