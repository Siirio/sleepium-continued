package dev.lull.evidence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import dev.lull.ClientMeter;
import dev.lull.DrawStats;
import dev.lull.SleepOut;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.management.JMException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

/**
 * {@code /sleepiumclient evidence <label> [seconds]}: one command, everything a game run has to leave behind, in
 * {@code <out dir>/evidence/<label>-<time>/}. Settle, heap histogram, the scored frame windows with nothing attached,
 * one attribution window (listener sampling, GPU sections, JFR - never scored), heap histogram again. The player
 * stays where the scene is (or moves as the scene asks); the run only measures.
 *
 * <p>Switches: -Dsleep.evidence.settle / resettle / windows / attributionSeconds (seconds, count), -Dsleep.evidence.listeners=false
 * (no sampling of who holds the client thread), -Dsleep.drawStats=true (GPU time per renderLevel section, "terrain" and "translucent"
 * being Embium's draws), -Dsleep.evidence.jfr=false (no recording).
 */
public final class EvidenceRun {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().serializeSpecialFloatingPointValues().create();
    private static final int SETTLE_S = Integer.getInteger("sleep.evidence.settle", 30);
    private static final int RESETTLE_S = Integer.getInteger("sleep.evidence.resettle", 10);
    private static final int WINDOWS = Integer.getInteger("sleep.evidence.windows", 2);
    private static final int ATTRIBUTION_S = Integer.getInteger("sleep.evidence.attributionSeconds", 30);
    private static final boolean LISTENERS = !"false".equals(System.getProperty("sleep.evidence.listeners"));
    private static final boolean JFR = !"false".equals(System.getProperty("sleep.evidence.jfr"));
    /** above 2184 average FPS a window this long overflows ClientMeter's frame store and is reported invalid */
    private static final int DEFAULT_SECONDS = Integer.getInteger("sleep.evidence.seconds", 60);
    private static final long SAMPLE_MILLIS = 1000;
    private static final long LISTENER_MILLIS = 2;

    private enum Kind { PAUSE, HEAP, SCORED, ATTRIBUTION }

    private record Step(Kind kind, String name, int seconds) {}

    private static EvidenceRun current;

    private final Path dir;
    private final String label;
    private final List<Step> steps;
    private final JsonObject manifest = new JsonObject();
    private final JsonArray windows = new JsonArray();
    private final JsonArray heap = new JsonArray();
    private final JsonArray errors = new JsonArray();
    private final Optional<ProcessMemory> process = ProcessMemory.open();
    private final MemorySampler memory;
    private ListenerSampler listeners;
    private jdk.jfr.Recording recording;
    private int step = -1;
    private long stepStart;
    private boolean windowStarted;
    private final TerrainReader terrain = new TerrainReader();
    private long minRegions = Long.MAX_VALUE;
    private long minCommands = Long.MAX_VALUE;
    private String sceneRefused;

    private EvidenceRun(Path dir, String label, int seconds) throws IOException {
        this.dir = dir;
        this.label = label;
        this.steps = plan(seconds);
        Files.createDirectories(dir);
        this.memory = MemorySampler.start(dir.resolve("memory.csv"), SAMPLE_MILLIS, process);
    }

    private static List<Step> plan(int seconds) {
        List<Step> plan = new ArrayList<>();
        plan.add(new Step(Kind.PAUSE, "settle", SETTLE_S));
        plan.add(new Step(Kind.HEAP, "before-windows", 1));
        for (int i = 1; i <= WINDOWS; i++) {
            plan.add(new Step(Kind.PAUSE, "settle-w" + i, RESETTLE_S));
            plan.add(new Step(Kind.SCORED, "w" + i, seconds));
        }
        if (LISTENERS || DrawStats.ON || JFR) {
            plan.add(new Step(Kind.PAUSE, "settle-attribution", RESETTLE_S));
            plan.add(new Step(Kind.ATTRIBUTION, "attribution", ATTRIBUTION_S));
        }
        plan.add(new Step(Kind.PAUSE, "settle-end", RESETTLE_S));
        plan.add(new Step(Kind.HEAP, "after-windows", 1));
        return plan;
    }

    public static boolean active() {
        return current != null;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("evidence").then(Commands.argument("label", StringArgumentType.word())
                .executes(ctx -> begin(ctx, DEFAULT_SECONDS))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(10, 600))
                        .executes(ctx -> begin(ctx, IntegerArgumentType.getInteger(ctx, "seconds")))));
    }

    private static int begin(CommandContext<CommandSourceStack> ctx, int seconds) {
        String label = StringArgumentType.getString(ctx, "label");
        String failure = start(label, seconds);
        if (failure != null) {
            ctx.getSource().sendFailure(Component.literal("evidence: " + failure));
            return 0;
        }
        return 1;
    }

    /** -Dsleep.evidence.auto=label: the run starts by itself this many seconds after the player is in a world */
    private static final String AUTO_LABEL = System.getProperty("sleep.evidence.auto");
    private static final int AUTO_DELAY_TICKS = Integer.getInteger("sleep.evidence.autoDelay", 120) * 20;
    /** -Dsleep.evidence.shot=S: a screenshot S seconds after the run started (what the camera sees) */
    private static final int SHOT_TICKS = Integer.getInteger("sleep.evidence.shot", 0) * 20;
    private static int shotTicks;
    private static int autoTicks;
    private static boolean autoStarted;

    /** @return null when the run started, else why it did not */
    private static String start(String label, int seconds) {
        Minecraft mc = Minecraft.getInstance();
        String refusal = current != null || ClientMeter.running() ? "a measurement is already running"
                : mc.level == null || mc.player == null ? "join a world first"
                : SETTLE_S < 0 || RESETTLE_S < 0 || WINDOWS < 1 || ATTRIBUTION_S < 1 ? "a sleep.evidence.* number is out of range" : null;
        if (refusal != null) return refusal;
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path dir = mc.gameDirectory.toPath().resolve(SleepOut.ROOT).resolve("evidence").resolve(label + "-" + stamp);
        try {
            current = new EvidenceRun(dir, label, seconds);
            current.describe(mc);
            current.save("running");
        } catch (IOException e) {
            LOGGER.error("evidence: cannot start in {}", dir, e);
            if (current != null) current.release();
            current = null;
            return "cannot write " + dir + ": " + e.getMessage();
        }
        say(String.format(Locale.ROOT, "evidence '%s': %d scored windows of %d s. Stay in the game, no menus. %s", label, WINDOWS, seconds, dir));
        if (mc.options.enableVsync().get() || mc.options.framerateLimit().get() < 260) say("evidence: VSync or a frame limit is on, FPS numbers will be capped");
        current.next();
        return null;
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (current == null) {
            Minecraft mc = Minecraft.getInstance();
            if (AUTO_LABEL != null && !autoStarted && mc.level != null && mc.player != null && ++autoTicks >= AUTO_DELAY_TICKS) {
                autoStarted = true;
                String failure = start(AUTO_LABEL, DEFAULT_SECONDS);
                if (failure != null) LOGGER.error("evidence: automatic start refused: {}", failure);
            }
            return;
        }
        if (SHOT_TICKS > 0 && ++shotTicks == SHOT_TICKS) {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), msg -> LOGGER.info("evidence: screenshot {}", msg.getString()));
        }
        EvidenceRun run = current;
        try {
            if (Minecraft.getInstance().level == null) run.end("aborted: the world was left");
            else run.advance();
        } catch (IOException e) {
            LOGGER.error("evidence: run failed", e);
            run.errors.add(String.valueOf(e));
            run.end("failed");
        }
    }

    private void advance() throws IOException {
        Step s = steps.get(step);
        long elapsed = System.nanoTime() - stepStart;
        switch (s.kind()) {
            case PAUSE -> {
                if (elapsed >= s.seconds() * 1_000_000_000L) next();
            }
            case HEAP -> {
                if (elapsed >= s.seconds() * 1_000_000_000L && !ClientMeter.running()) {
                    heapSnapshot(s.name());
                    next();
                }
            }
            case SCORED, ATTRIBUTION -> {
                if (!windowStarted) startWindow(s);
                else if (!ClientMeter.running()) {
                    finishWindow(s);
                    if (current == this) next();
                }
            }
        }
    }

    private void next() {
        step++;
        stepStart = System.nanoTime();
        windowStarted = false;
        if (step >= steps.size()) {
            end("done");
            return;
        }
        Step s = steps.get(step);
        memory.phase(s.name(), s.kind() == Kind.SCORED);
        if (s.kind() == Kind.HEAP) say("evidence: heap histogram, the game freezes for some seconds");
        announceWindow();
    }

    /** said as the settling before a window starts: a chat line at the window's own start would be drawn inside it */
    private void announceWindow() {
        if (step + 1 >= steps.size() || steps.get(step).kind() != Kind.PAUSE) return;
        Step next = steps.get(step + 1);
        if (next.kind() != Kind.SCORED && next.kind() != Kind.ATTRIBUTION) return;
        String window = next.kind() == Kind.ATTRIBUTION ? "attribution window (not scored)" : "scored window " + next.name();
        say("evidence: " + window + " of " + next.seconds() + " s starts in " + steps.get(step).seconds() + " s");
    }

    private void startWindow(Step s) throws IOException {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null && !(mc.screen instanceof ChatScreen)) return;   // a window over a menu is not play: wait
        boolean attribution = s.kind() == Kind.ATTRIBUTION;
        if (attribution && JFR) startRecording();
        if (attribution && LISTENERS) listeners = ListenerSampler.start(Thread.currentThread(), LISTENER_MILLIS, ClientMeter::recording);
        if (!attribution) terrain.resetLast();
        ClientMeter.startWindow(s.seconds(), label + "-" + s.name(), attribution);
        windowStarted = true;
    }

    private void startRecording() throws IOException {
        try {
            recording = new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));
            recording.setDestination(dir.resolve("attribution.jfr"));
            recording.start();
        } catch (ParseException e) {
            throw new IOException("the JDK's JFR profile configuration cannot be read", e);
        }
    }

    private void finishWindow(Step s) throws IOException {
        ClientMeter.Window w = ClientMeter.lastWindow().orElseThrow(() -> new IllegalStateException("window " + s.name() + " left no result"));
        stopRecording();
        if (listeners != null) {
            long nanos = w.endNanos() - w.startNanos();
            Files.writeString(dir.resolve("listeners.txt"), listeners.stop(w.frameNanos().length, nanos));
            listeners = null;
        }
        String frames = "frames-" + s.name() + ".csv";
        StringBuilder csv = new StringBuilder("frame_ns\n");
        for (long ns : w.frameNanos()) csv.append(ns).append('\n');
        Files.writeString(dir.resolve(frames), csv);
        boolean scored = s.kind() == Kind.SCORED;
        String refusal = scored ? terrain.refusal() : null;
        if (scored && terrain.present()) {
            minRegions = Math.min(minRegions, terrain.regions());
            minCommands = Math.min(minCommands, terrain.commands());
        }
        JsonObject o = new JsonObject();
        o.addProperty("name", s.name());
        o.addProperty("scored", scored);
        o.addProperty("valid", w.valid() && refusal == null);
        if (scored && terrain.present()) {
            o.addProperty("visible_regions", terrain.regions());
            o.addProperty("draw_commands", terrain.commands());
        }
        if (refusal != null) {
            o.addProperty("scene_refusal", refusal);
            LOGGER.error("evidence: window {} is not scored: {}", s.name(), refusal);
            errors.add(s.name() + ": " + refusal);
            sceneRefused = refusal;
        }
        o.addProperty("screen_ticks", w.screenTicks());
        o.addProperty("frames_file", frames);
        if (Files.exists(w.report())) {
            String report = "report-" + s.name() + ".txt";
            Files.copy(w.report(), dir.resolve(report), StandardCopyOption.REPLACE_EXISTING);
            o.addProperty("report_file", report);
        }
        process.ifPresent(p -> {
            o.addProperty("start_qpc_ms", p.counterMillisAt(w.startNanos()));
            o.addProperty("end_qpc_ms", p.counterMillisAt(w.endNanos()));
        });
        windows.add(o);
        save("running");
        if (sceneRefused != null) end("invalid: " + sceneRefused);   // nothing more is scored in a scene that shows no terrain
    }

    private void heapSnapshot(String point) throws IOException {
        try {
            heap.add(GSON.toJsonTree(HeapSnapshot.take(dir, point)));
        } catch (JMException | IllegalArgumentException e) {
            LOGGER.error("evidence: no class histogram at {}", point, e);
            errors.add("heap " + point + ": " + e);
        }
        save("running");
    }

    private void stopRecording() {
        if (recording == null) return;
        recording.stop();
        recording.close();
        recording = null;
    }

    private void release() {
        if (listeners != null) listeners.close();
        listeners = null;
        stopRecording();
        memory.close();
    }

    private void end(String status) {
        current = null;
        release();
        try {
            save(status);
            Files.writeString(dir.resolve("done.txt"), status + "\n");   // what the runner script waits for
        } catch (IOException e) {
            LOGGER.error("evidence: cannot write the end of the run in {}", dir, e);
        }
        say("evidence '" + label + "': " + status + " -> " + dir);
    }

    private void save(String status) throws IOException {
        manifest.addProperty("status", status);
        if (minRegions != Long.MAX_VALUE) {
            manifest.addProperty("visible_regions", minRegions);   // the smallest over the scored windows: one empty window spoils the run
            manifest.addProperty("draw_commands", minCommands);
        }
        manifest.add("windows", windows);
        manifest.add("heap", heap);
        manifest.add("errors", errors);
        Files.writeString(dir.resolve("manifest.json"), GSON.toJson(manifest));
    }

    /** what makes two runs comparable */
    private void describe(Minecraft mc) {
        manifest.addProperty("label", label);
        manifest.addProperty("pid", ProcessHandle.current().pid());
        process.ifPresent(p -> manifest.addProperty("qpc_frequency", p.counterFrequency()));
        manifest.addProperty("minecraft", mc.getLaunchedVersion());
        manifest.addProperty("gpu", com.mojang.blaze3d.platform.GlUtil.getRenderer());
        manifest.addProperty("framebuffer", mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
        manifest.addProperty("render_distance", mc.options.renderDistance().get());
        manifest.addProperty("simulation_distance", mc.options.simulationDistance().get());
        manifest.addProperty("vsync", mc.options.enableVsync().get());
        manifest.addProperty("framerate_limit", mc.options.framerateLimit().get());
        manifest.addProperty("fov", mc.options.fov().get());
        manifest.addProperty("shader_pack", dev.lull.optsupport.ShaderPack.on());
        manifest.addProperty("max_heap", Runtime.getRuntime().maxMemory());
        manifest.addProperty("scene_guard", terrain.present() ? "embium" : "absent (Embium not loaded: no scene check)");
        manifest.addProperty("dh", DistantHorizons.rendering(mc.gameDirectory.toPath()));
        boolean nativeNoise = Boolean.getBoolean("lab.native.noise");
        boolean nativeSections = Boolean.getBoolean("lab.native.sections");
        boolean nativeAvailable = (nativeNoise || nativeSections) && dev.lull.nat.NativeLoader.available();
        manifest.addProperty("native", nativeAvailable);
        JsonObject nativeDetail = new JsonObject();
        nativeDetail.addProperty("available", nativeAvailable);
        nativeDetail.addProperty("noise", nativeNoise);
        nativeDetail.addProperty("sections", nativeSections);
        manifest.add("native_detail", nativeDetail);
        manifest.addProperty("dimension", mc.level.dimension().location().toString());
        manifest.addProperty("position", String.format(Locale.ROOT, "%.2f %.2f %.2f %.1f %.1f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYRot(), mc.player.getXRot()));
        manifest.add("jvm_args", GSON.toJsonTree(ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(a -> a.startsWith("-X") || a.startsWith("-Dsleep.") || a.startsWith("-Dlab.")).toList()));
        JsonObject mods = new JsonObject();
        ModList.get().getMods().forEach(m -> mods.addProperty(m.getModId(), m.getVersion().toString()));
        manifest.add("mods", mods);
    }

    /** Embium's TerrainStats by reflection: Embium may be absent (then there is no guard, and the manifest says so) */
    private static final class TerrainReader {
        private static final String CLASS = "me.jellysquid.mods.sodium.client.render.chunk.TerrainStats";
        private final java.lang.reflect.Method regions;
        private final java.lang.reflect.Method commands;
        private final java.lang.reflect.Method reset;

        TerrainReader() {
            java.lang.reflect.Method r = null, c = null, z = null;
            try {
                Class<?> type = Class.forName(CLASS);
                r = type.getMethod("lastRegions");
                c = type.getMethod("lastDrawCommands");
                z = type.getMethod("resetLast");
            } catch (ReflectiveOperationException | LinkageError e) {
                r = c = z = null;
                LOGGER.info("evidence: Embium's TerrainStats is not there, the scene guard is off ({})", e.toString());
            }
            regions = r;
            commands = c;
            reset = z;
        }

        boolean present() {
            return reset != null;
        }

        void resetLast() {
            if (present()) invoke(reset);
        }

        long regions() {
            return present() ? invoke(regions) : -1;
        }

        long commands() {
            return present() ? invoke(commands) : -1;
        }

        /** null when the scene is valid or there is no guard */
        String refusal() {
            return present() ? SceneGuard.refusal(regions(), commands()) : null;
        }

        private static long invoke(java.lang.reflect.Method m) {
            try {
                return ((Number) m.invoke(null)).longValue();
            } catch (ReflectiveOperationException e) {
                LOGGER.error("evidence: cannot read {}", m, e);
                return -1;
            }
        }
    }

    /** whether Distant Horizons draws: the mod's own config (rendererMode DISABLED = off), false when the mod is not loaded */
    private static final class DistantHorizons {
        static boolean rendering(Path gameDirectory) {
            if (!ModList.get().isLoaded("distanthorizons")) return false;
            Path file = gameDirectory.resolve("config").resolve("DistantHorizons.toml");
            try {
                for (String line : Files.readAllLines(file)) {
                    String t = line.strip();
                    if (t.startsWith("rendererMode")) return !t.toUpperCase(Locale.ROOT).contains("DISABLED");
                }
            } catch (IOException e) {
                LOGGER.warn("evidence: cannot read {}: {}", file, e.toString());
            }
            return true;   // loaded, no readable setting: DH's default is rendering
        }
    }

    private static void say(String message) {
        LOGGER.info("{}", message);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(message), false);
    }
}
