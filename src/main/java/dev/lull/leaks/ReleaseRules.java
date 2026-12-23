package dev.lull.leaks;

import static dev.lull.leaks.ReleaseRules.When.CLIENT_CLONE;
import static dev.lull.leaks.ReleaseRules.When.CLIENT_GONE;
import static dev.lull.leaks.ReleaseRules.When.CLIENT_LOGOUT;
import static dev.lull.leaks.ReleaseRules.When.SERVER_CLONE;
import static dev.lull.leaks.ReleaseRules.When.SERVER_LOGOUT;
import static dev.lull.leaks.ReleaseRules.When.SERVER_STOPPED;
import static dev.lull.leaks.ReleaseRules.When.SERVER_UNLOAD;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

/**
 * The releases that are only a static reference to let go: mods' (AllTheLeaks-class) and Sleepium's own. A rule that
 * cannot find its class or field (another version of the mod) is logged once and left alone from then on.
 */
public final class ReleaseRules {
    private ReleaseRules() {}

    /** the event a rule runs at; SERVER_UNLOAD carries the level, the CLONE and LOGOUT ones the old player */
    public enum When { CLIENT_GONE, CLIENT_CLONE, CLIENT_LOGOUT, SERVER_UNLOAD, SERVER_CLONE, SERVER_LOGOUT, SERVER_STOPPED }

    public enum Op { SET, CLEAR, REMOVE_KEY, CALL }

    /**
     * @param name  the switch
     * @param mod   the mod the class belongs to; null: a root of Sleepium's own
     * @param flag  our own feature's system property, without which the class holds nothing (never loaded for it); null: none
     */
    public record Rule(String name, String mod, String flag, Set<When> when, Op op, String type, String path, Supplier<Object> value) {
        public boolean applies(Predicate<String> loaded, Predicate<String> on) {
            if (!on.test(name)) return false;
            if (mod == null) return flag == null || Boolean.getBoolean(flag);
            return loaded.test(mod) && !loaded.test("alltheleaks");
        }
    }

    public static final List<Rule> ALL = rules();
    private static final Set<Rule> FAILED = ConcurrentHashMap.newKeySet();

    private static List<Rule> rules() {
        List<Rule> r = new ArrayList<>();
        mod(r, "ae2", "ae2", Op.REMOVE_KEY, "appeng.util.FakePlayer", "FAKE_PLAYERS", SERVER_UNLOAD);
        String terminals = "de.mari_023.ae2wtlib.wct.CraftingTerminalHandler";
        mod(r, "ae2wtlib", "ae2wtlib", Op.REMOVE_KEY, terminals, "players", CLIENT_CLONE, SERVER_CLONE, SERVER_LOGOUT);
        mod(r, "ae2wtlib", "ae2wtlib", Op.CLEAR, terminals, "players", SERVER_STOPPED);
        mod(r, "create", "create", Op.SET, "com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem",
                "lastActiveDamageSource", CLIENT_GONE, SERVER_CLONE, SERVER_STOPPED);
        mod(r, "createaddition", "createaddition", Op.REMOVE_KEY, "com.mrh0.createaddition.energy.network.EnergyNetworkManager",
                "instances", SERVER_UNLOAD);
        mod(r, "journeymap", "journeymap", Op.SET, "journeymap.common.Journeymap", "instance.server", SERVER_STOPPED);
        for (String comparator : List.of("entityDistanceComparator", "entityDTODistanceComparator"))
            mod(r, "journeymap", "journeymap", Op.SET, "journeymap.client.model.EntityHelper", comparator + ".player",
                    CLIENT_GONE, CLIENT_CLONE);
        r.add(new Rule("findme", "findme", null, EnumSet.of(CLIENT_GONE), Op.SET, "com.buuz135.findme.FindMeModClient",
                "lastRenderedStack", () -> ItemStack.EMPTY));
        mod(r, "iceberg", "iceberg", Op.REMOVE_KEY, "com.anthonyhilyard.iceberg.util.EntityCollector", "wrappedLevelsMap", CLIENT_GONE);
        for (String field : List.of("armorStand", "horse", "entity", "blockEntity"))
            mod(r, "iceberg", "iceberg", Op.SET, "com.anthonyhilyard.iceberg.renderer.CustomItemRenderer", field, CLIENT_GONE);
        String irons = "io.redspace.ironsspellbooks.";
        mod(r, "ironsspellbooks", "irons_spellbooks", Op.SET, irons + "player.ClientMagicData", "spellSelectionManager",
                CLIENT_CLONE, CLIENT_LOGOUT);
        mod(r, "ironsspellbooks", "irons_spellbooks", Op.SET, irons + "gui.overlays.SpellBarOverlay", "lastSelection",
                CLIENT_CLONE, CLIENT_LOGOUT);
        mod(r, "ironsspellbooks", "irons_spellbooks", Op.CALL, irons + "entity.mobs.dead_king_boss.DeadKingMusicManager",
                "hardStop", CLIENT_GONE);
        mod(r, "easyvillagers", "easy_villagers", Op.CLEAR, "de.maxhenkel.easyvillagers.ItemTileEntityCache", "CACHE", CLIENT_GONE);
        mod(r, "easyvillagers", "easy_villagers", Op.CLEAR, "de.maxhenkel.easyvillagers.items.ModItems",
                "VILLAGER.get().cachedVillagers", CLIENT_GONE);
        for (String field : List.of("openScreen", "handler", "oldSelectedSlot"))
            mod(r, "mousetweaks", "mousetweaks", Op.SET, "yalter.mousetweaks.Main", field, CLIENT_CLONE, CLIENT_LOGOUT);
        for (String field : List.of("updateTicks", "lastDayTimes"))
            mod(r, "sereneseasons", "sereneseasons", Op.REMOVE_KEY, "sereneseasons.season.SeasonHandler", field, SERVER_UNLOAD);
        mod(r, "powah", "powah", Op.REMOVE_KEY, "owmii.powah.block.cable.CableNet", "loadedCables", CLIENT_GONE);
        mod(r, "alexsmobs", "alexsmobs", Op.REMOVE_KEY, "com.github.alexthe666.alexsmobs.event.ServerEvents",
                "BEACHED_CACHALOT_WHALE_SPAWNER_MAP", SERVER_UNLOAD);
        mod(r, "alexsmobs", "alexsmobs", Op.REMOVE_KEY, "com.github.alexthe666.alexsmobs.world.AMWorldData", "dataMap", SERVER_UNLOAD);
        mod(r, "badpackets", "badpackets", Op.CLEAR, "lol.bai.badpackets.impl.registry.ChannelRegistry", "C2S.handlers", SERVER_STOPPED);
        mod(r, "etf", "entity_texture_features", Op.CLEAR, "traben.entity_texture_features.features.ETFManager",
                "getInstance().PLAYER_TEXTURE_MAP", CLIENT_LOGOUT);

        String mana = "vazkii.botania.common.handler.ManaNetworkHandler";
        for (String field : List.of("instance.manaPools", "instance.manaCollectors"))
            mod(r, "botania", "botania", Op.REMOVE_KEY, mana, field, CLIENT_GONE, SERVER_UNLOAD);
        mod(r, "botania", "botania", Op.CLEAR, "vazkii.botania.common.block.block_entity.red_string.RedStringInterceptorBlockEntity",
                "interceptors", SERVER_STOPPED);
        for (String field : List.of("gameModeButton", "allowCheatsButton", "difficultyButton"))
            mod(r, "difficultylock", "difficultylock", Op.SET, "com.serilum.difficultylock_common_forge.util.Util", field, SERVER_STOPPED);
        mod(r, "ftblibrary", "ftblibrary", Op.SET, "dev.ftb.mods.ftblibrary.ui.GuiHelper", "BLANK_GUI.prevScreen",
                CLIENT_CLONE, CLIENT_LOGOUT);
        mod(r, "pneumaticcraft", "pneumaticcraft", Op.CLEAR, "me.desht.pneumaticcraft.client.gui.pneumatic_armor.ArmorMainScreen",
                "getInstance().upgradeOptions", CLIENT_CLONE, CLIENT_LOGOUT);
        mod(r, "integratedtunnels", "integratedtunnels", Op.CALL, "org.cyclops.integratedtunnels.core.TunnelHelpers",
                "CACHE_INV_CHECKS.invalidateAll", SERVER_STOPPED);

        // Sleepium's own: what a finished walk or pass leaves pointing at the level it ran in
        String parallel = "lab.opt.ParallelEntitiesMixin", items = "lab.opt.ServerParallelItemsMixin", compat = "lab.merged.compat";
        for (String field : List.of("tick", "asyncTick"))
            own(r, "ownwalks", parallel, Op.SET, "dev.lull.optsupport.ParallelEntities", field, CLIENT_GONE);
        for (String field : List.of("CHUNKS", "INDEX"))
            own(r, "ownwalks", items, Op.CLEAR, "dev.lull.optsupport.ServerParallelItems", field, SERVER_STOPPED);
        own(r, "ownwalks", items, Op.CLEAR, "dev.lull.optsupport.SpecTicks", "ctChunks", SERVER_STOPPED);
        own(r, "ownwalks", items, Op.SET, "dev.lull.optsupport.SpecTicks", "ctLevel", SERVER_STOPPED);
        own(r, "ownwalks", "lab.opt.TrackParMixin", Op.CLEAR, "dev.lull.optsupport.TrackPar", "moved", SERVER_STOPPED);
        String spread = "dev.lull.merged.compat.core.SpreadEntityTicks";
        own(r, "ownspread", compat, Op.CLEAR, spread, "QUEUE", CLIENT_GONE);
        for (String field : List.of("owner", "ticker"))
            own(r, "ownspread", compat, Op.SET, spread, field, CLIENT_GONE);
        r.add(new Rule("ownspread", null, compat, EnumSet.of(CLIENT_GONE), Op.SET, spread, "head", () -> 0));
        own(r, "ownposes", "lab.opt.TickAsyncMixin", Op.CALL, "dev.lull.optsupport.TickPoses", "release", CLIENT_GONE);
        own(r, "ownserver", null, Op.SET, "dev.lull.net.EarlyAnswers", "server", SERVER_STOPPED);
        own(r, "ownserver", null, Op.CALL, "dev.lull.net.StallHeartbeat", "stopped", SERVER_STOPPED);
        return List.copyOf(r);
    }

    private static void mod(List<Rule> into, String name, String mod, Op op, String type, String path, When first, When... more) {
        into.add(new Rule(name, mod, null, EnumSet.of(first, more), op, type, path, () -> null));
    }

    private static void own(List<Rule> into, String name, String flag, Op op, String type, String path, When when) {
        into.add(new Rule(name, null, flag, EnumSet.of(when), op, type, path, () -> null));
    }

    /** every rule of this event that applies; subject: the level or player the event is about */
    public static void run(When when, Object subject) {
        for (Rule rule : ALL) {
            if (!rule.when().contains(when) || FAILED.contains(rule) || !rule.applies(LeakSwitches::installed, LeakSwitches::on))
                continue;
            try {
                apply(rule, Class.forName(rule.type(), true, ReleaseRules.class.getClassLoader()), subject);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                FAILED.add(rule);
                LogUtils.getLogger().warn("[sleep/leaks] {}: {}.{} left alone", rule.name(), rule.type(), rule.path(), e);
            }
        }
    }

    private static void apply(Rule rule, Class<?> type, Object subject) throws ReflectiveOperationException {
        switch (rule.op()) {
            case SET -> StaticRefs.set(type, rule.path(), rule.value().get());
            case CLEAR -> StaticRefs.clear(type, rule.path());
            case REMOVE_KEY -> StaticRefs.removeKey(type, rule.path(), subject);
            case CALL -> StaticRefs.call(type, rule.path());
        }
    }
}
