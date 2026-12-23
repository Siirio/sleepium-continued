package dev.lull.unit;

import com.google.gson.Gson;
import dev.lull.evidence.HeapSnapshot;
import dev.lull.evidence.ListenerSampler;
import dev.lull.evidence.MemorySampler;
import dev.lull.evidence.ProcessMemory;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.management.JMException;

/** Checks of the evidence run's plain Java parts; the histogram, memory counters and sampler threads run for real. */
public final class EvidenceChecks {
    private EvidenceChecks() {}

    public static void run() {
        try {
            histogramTotals();
            processCounters();
            listenerAttribution();
            liveSnapshot();
        } catch (IOException | JMException | InterruptedException e) {
            throw new AssertionError("evidence checks", e);
        }
        System.out.println("evidence checks passed");
    }

    private static void histogramTotals() {
        String histogram = " num     #instances         #bytes  class name (module)\n"
                + "-------------------------------------------------------\n"
                + "   1:             3             96  java.lang.String (java.base@17.0.15)\n"
                + "   2:             1             16  java.lang.Object (java.base@17.0.15)\n"
                + "Total             4            112\n";
        check(HeapSnapshot.parseTotals(histogram).equals(new HeapSnapshot.Totals(4, 112)), "histogram total line");
        rejects(() -> HeapSnapshot.parseTotals("no total here"), "histogram without a total");
    }

    private static void processCounters() {
        ByteBuffer b = ByteBuffer.allocate(ProcessMemory.COUNTERS_BYTES).order(ByteOrder.nativeOrder());
        b.putLong(8, 3_000).putLong(16, 2_000).putLong(72, 5_000);
        check(ProcessMemory.decode(b).equals(new ProcessMemory.Counters(2_000, 3_000, 5_000)), "memory counter offsets");
        rejects(() -> ProcessMemory.decode(ByteBuffer.allocate(72)), "a short counter buffer");
    }

    private static StackTraceElement frame(String module, String type, String method) {
        return new StackTraceElement(null, module, null, type, method, null, -1);
    }

    private static void listenerAttribution() {
        StackTraceElement post = frame("net.minecraftforge.eventbus", "net.minecraftforge.eventbus.EventBus", "post");
        StackTraceElement render = frame("minecraft", "net.minecraft.client.Minecraft", "runTick");
        StackTraceElement[] annotated = {
                frame("java.base", "java.util.HashMap", "get"),
                frame("create", "com.simibubi.create.Overlay", "render"),
                frame("create", "com.simibubi.create.__Overlay_onTick_ClientTickEvent", "invoke"),
                frame("net.minecraftforge.eventbus", "net.minecraftforge.eventbus.ASMEventHandler", "invoke"),
                post, render};
        // the listener's own frame, not the helper it is in: the frame the dispatch called
        check(ListenerSampler.attribute(annotated).equals(owned("create", "com.simibubi.create.Overlay#render")), "@SubscribeEvent listener");
        StackTraceElement[] lambdaOnComposite = {
                frame("jei", "mezz.jei.Gui", "lambda$new$0"),
                frame(null, "dev.lull.bus.CompositeDispatcher", "dispatch"),
                frame(null, "dev.lull.optsupport.CompositeEventBus", "postFull0"),
                frame(null, "dev.lull.optsupport.CompositeEventBus", "post"),
                render};
        check(ListenerSampler.attribute(lambdaOnComposite).equals(owned("jei", "mezz.jei.Gui#lambda$new$0")), "lambda on the composite bus");
        StackTraceElement[] nested = {
                frame("inner", "a.Inner", "on"),
                post,
                frame("outer", "a.Outer", "on"),
                post};
        check(ListenerSampler.attribute(nested).equals(owned("inner", "a.Inner#on")), "a post inside a listener: the inner listener");
        StackTraceElement[] dispatching = {
                frame("net.minecraftforge.eventbus", "net.minecraftforge.eventbus.ListenerList", "getListeners"), post, render};
        ListenerSampler.Attribution d = ListenerSampler.attribute(dispatching);
        check(d.inEvent() && d.listener().isEmpty(), "dispatch itself belongs to no mod");
        ListenerSampler.Attribution outside = ListenerSampler.attribute(new StackTraceElement[] {render});
        check(!outside.inEvent() && outside.listener().isEmpty(), "outside any event");
        rejects(() -> ListenerSampler.start(Thread.currentThread(), 0, () -> true), "a zero sampling interval");
    }

    private static ListenerSampler.Attribution owned(String mod, String method) {
        return new ListenerSampler.Attribution(true, Optional.of(new ListenerSampler.Listener(mod, method)));
    }

    private static void liveSnapshot() throws IOException, JMException, InterruptedException {
        Path dir = Files.createTempDirectory("sleep-evidence");
        HeapSnapshot h = HeapSnapshot.take(dir, "unit");
        // the manifest's keys that scripts/analyze_evidence.py reads
        check(new Gson().toJsonTree(h).getAsJsonObject().keySet().containsAll(List.of("point", "liveBytes", "afterGc", "max")),
                "heap snapshot keys: " + h);
        check(h.instances() > 0 && h.liveBytes() > 0 && h.used() > 0 && h.collections() > 0, "histogram after a collection: " + h);
        check(Files.size(dir.resolve(h.file())) > 0, "histogram written");
        rejects(() -> {
            try {
                HeapSnapshot.take(dir, "../escape");
            } catch (IOException | JMException e) {
                throw new AssertionError(e);
            }
        }, "a point name that is a path");

        Optional<ProcessMemory> process = ProcessMemory.open();
        if (System.getProperty("os.name").startsWith("Windows")) {
            ProcessMemory p = process.orElseThrow(() -> new AssertionError("no process memory on Windows"));
            ProcessMemory.Counters c = p.counters().orElseThrow(() -> new AssertionError("no counters"));
            check(c.workingSet() > 1 << 20 && c.peakWorkingSet() >= c.workingSet() && c.privateBytes() > 1 << 20, "counters of this process: " + c);
            long before = System.nanoTime();
            Thread.sleep(50);
            double elapsed = p.counterMillisAt(System.nanoTime()) - p.counterMillisAt(before);
            check(elapsed > 40 && elapsed < 1_000, "the counter clock follows nanoTime: " + elapsed);
        }
        Path csv = dir.resolve("memory.csv");
        try (MemorySampler sampler = MemorySampler.start(csv, 10, process)) {
            sampler.phase("check", false);
            Thread.sleep(200);
            sampler.phase("scored", true);
            Thread.sleep(100);   // the row in progress is written
            long held = Files.size(csv);
            Thread.sleep(200);
            check(Files.size(csv) == held, "nothing is written while a phase is held");
        }
        List<String> rows = Files.readAllLines(csv);
        check(rows.size() > 2 && rows.get(0).equals(MemorySampler.HEADER), "memory rows written");
        int columns = MemorySampler.HEADER.split(",").length;
        check(rows.stream().allMatch(r -> r.split(",", -1).length == columns), "every row has every column");
        check(rows.stream().anyMatch(r -> r.split(",", -1)[2].equals("check")), "rows carry the phase");
        check(rows.get(rows.size() - 1).split(",", -1)[2].equals("scored"), "held rows are written at the end");
        try (var files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator) Files.delete(f);
        }
        Files.delete(dir);
    }

    private static void rejects(Runnable call, String what) {
        try {
            call.run();
        } catch (IllegalArgumentException e) {
            return;
        }
        throw new AssertionError("accepted: " + what);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
