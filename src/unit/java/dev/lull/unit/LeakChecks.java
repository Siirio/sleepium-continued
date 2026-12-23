package dev.lull.unit;

import dev.lull.leaks.LeakSwitches;
import dev.lull.leaks.ReleaseRules;
import dev.lull.leaks.StaticRefs;
import dev.lull.leaks.VanillaReleases;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.server.players.PlayerList;

/** The releases of dev.lull.leaks: what a path lets go, when a rule applies, and that what they name is there. */
public final class LeakChecks {
    private LeakChecks() {}

    public static void run() throws ReflectiveOperationException, IOException {
        paths();
        whenRulesApply();
        namedThingsExist();
        everySwitchHasADefault();
    }

    /** a mod's static state, as the rules see it */
    static final class Held {
        static Held instance = new Held();
        static final Map<String, Integer> BY_LEVEL = new HashMap<>();
        static final Object[] WALK = new Object[2];
        static String last = "player";
        static int calls;
        Object server = "server";
        final List<String> seen = new ArrayList<>();

        static Held get() {
            return instance;
        }

        static void stop() {
            calls++;
        }
    }

    private static void paths() throws ReflectiveOperationException {
        Held.BY_LEVEL.put("overworld", 1);
        Held.BY_LEVEL.put("nether", 2);
        StaticRefs.removeKey(Held.class, "BY_LEVEL", "nether");
        check(Held.BY_LEVEL.equals(Map.of("overworld", 1)), "only the unloaded level's entry goes");
        StaticRefs.clear(Held.class, "BY_LEVEL");
        check(Held.BY_LEVEL.isEmpty(), "a map emptied");
        Held.WALK[0] = "entity";
        StaticRefs.clear(Held.class, "WALK");
        check(Held.WALK.length == 2 && Held.WALK[0] == null, "an array filled with null");
        Held.instance.seen.add("player");
        StaticRefs.clear(Held.class, "get().seen");
        check(Held.instance.seen.isEmpty(), "a collection behind a method");
        StaticRefs.set(Held.class, "instance.server", null);
        check(Held.instance.server == null, "a field of the held instance");
        StaticRefs.set(Held.class, "last", null);
        check(Held.last == null, "a static field");
        StaticRefs.call(Held.class, "stop");
        check(Held.calls == 1, "a static method called once");
        Held.instance = null;
        StaticRefs.set(Held.class, "instance.server", "x");
        StaticRefs.clear(Held.class, "get().seen");
        boolean missing = false;
        try {
            StaticRefs.set(Held.class, "gone", null);
        } catch (NoSuchFieldException expected) {
            missing = true;
        }
        check(missing, "another version of a mod: the missing field is reported, not passed over");
    }

    private static void whenRulesApply() {
        ReleaseRules.Rule mod = rule("ae2", "ae2");
        Set<String> pack = Set.of("ae2");
        check(mod.applies(pack::contains, name -> true), "the mod is there and the switch is on");
        check(!mod.applies(pack::contains, name -> false), "switch off");
        check(!mod.applies(Set.of()::contains, name -> true), "the mod is absent");
        check(!mod.applies(Set.of("ae2", "alltheleaks")::contains, name -> true), "gives way to AllTheLeaks");
        ReleaseRules.Rule own = rule("ownserver", null);
        check(own.applies(Set.of("alltheleaks")::contains, name -> true), "our own roots are released beside AllTheLeaks too");
        check(!own.applies(pack::contains, name -> false), "switch off, our own");
        String key = LeakSwitches.PREFIX + "unitcheck";
        check(!LeakSwitches.on("unitcheck"), "a switch is off unless set");
        System.setProperty(key, "true");
        check(LeakSwitches.on("unitcheck") && LeakSwitches.fix("unitcheck"), "set, and no mod list: on");
        System.clearProperty(key);
    }

    private static ReleaseRules.Rule rule(String name, String mod) {
        return ReleaseRules.ALL.stream().filter(r -> r.name().equals(name) && java.util.Objects.equals(r.mod(), mod))
                .findFirst().orElseThrow(() -> new AssertionError("no rule " + name));
    }

    /** our own fields and Minecraft's and Forge's by type: a rename would otherwise only show in a game's log */
    private static void namedThingsExist() throws ReflectiveOperationException {
        ClassLoader loader = LeakChecks.class.getClassLoader();
        for (ReleaseRules.Rule r : ReleaseRules.ALL) {
            if (r.mod() != null) continue;
            Class<?> type = Class.forName(r.type(), false, loader);
            if (r.op() == ReleaseRules.Op.CALL) type.getDeclaredMethod(r.path());
            else StaticRefs.field(type, r.path());
        }
        check(!VanillaReleases.fieldsOf(PlayerList.class, Map.class).isEmpty(), "the player list's maps");
        check(VanillaReleases.fieldsOf(Connection.class, PacketListener.class).size() >= 1, "a connection's packet listener");
        check(VanillaReleases.fakeConnections().size() == 1, "the fake players' shared connection");
        check(VanillaReleases.fieldsOf(EnderDragonRenderer.class, EntityModel.class).size() == 1, "the dragon's model");
    }

    private static void everySwitchHasADefault() throws IOException {
        List<String> defaults = Files.readAllLines(Path.of("defaults.txt"));
        for (ReleaseRules.Rule r : ReleaseRules.ALL)
            check(defaults.contains("-D" + LeakSwitches.PREFIX + r.name() + "=true"), "a default for " + r.name());
        // the switches asked in code, not through a rule
        Pattern asked = Pattern.compile("(?:fix|wanted)\\(\"([a-z_]+)\"");
        List<Path> sources;
        try (Stream<Path> found = Files.walk(Path.of("src/main/java/dev/lull/leaks"))) {
            sources = found.filter(path -> path.toString().endsWith(".java")).toList();
        }
        for (Path source : sources) {
            Matcher name = asked.matcher(Files.readString(source));
            while (name.find())
                check(defaults.contains("-D" + LeakSwitches.PREFIX + name.group(1) + "=true"), "a default for " + name.group(1));
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
