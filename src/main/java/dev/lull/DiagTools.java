package dev.lull;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Starts the measurement and test tools. Not in the release jar (release-exclude.txt): SleepMod looks this class up by
 * name, so it is the one entry into everything that is left out.
 */
public final class DiagTools {
    private DiagTools() {}

    public static void init(IEventBus gameBus) {
        if (Boolean.getBoolean("sleep.test.tickListener")) dev.compatprobe.TickListenerProbe.register();
        if (Boolean.getBoolean("sleep.test.modlike")) testmods.modlikestate.ModLikeState.register();   // test: mods' mixins with thread-unsafe state in vanilla ticks
        if (Boolean.getBoolean("sleep.test.escape") && FMLEnvironment.dist.isClient()) dev.compatprobe.EscapeProbe.register();   // (issue #11 test: a listener writing into the game's buffers)
        if (Boolean.getBoolean("sleep.test.compatProbe")) dev.compatprobe.CompatProbe.register();
        abSwitches();
        if (dev.lull.optsupport.NetOrderVerify.ON) {   // measurement only: the order check with /sleep bots measure
            dev.lull.optsupport.NetOrderVerify.register();
            Probes.netOut = (connection, packet) -> {
                if (connection instanceof dev.lull.optsupport.NetOrderVerify.Holder h)
                    h.sleep$orderState().out((net.minecraft.network.protocol.Packet<?>) packet);
            };
        }
        if (IoScout.ON) Probes.io = IoScout::batch;
        TickTimer.INSTANCE.register(gameBus);
        EventCounter.INSTANCE.attach(gameBus);
        EventBench.registerListeners(gameBus);
        gameBus.addListener(SleepCommand::register);
        gameBus.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.START) NetBench.onTickStart();   // 1.21.1: ServerTickEvent.Pre
        });
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.level.ChunkEvent.Load.class, GenBench::onChunkLoad);
        dev.lull.net.BulkSelfTest.register();
        if (FMLEnvironment.dist.isClient()) client(gameBus);
    }

    /** its own method: the client classes are named only on a client */
    private static void client(IEventBus gameBus) {
        Probes.meter = ClientMeter::measuring;
        Probes.meterFrame = ClientMeter::frameIndex;
        ClientMeter.register(gameBus);
        if (DrawStats.ON) Probes.draw = new Probes.Draw() {
            @Override public void section(String name) { DrawStats.section(name); }

            @Override public void phaseBegin(int phase) { DrawStats.phaseBegin(phase); }

            @Override public void phaseEnd(int phase) { DrawStats.phaseEnd(phase); }
        };
    }

    /** the runtime switches of interleaved A/B windows (/sleep bots ab); each lambda loads its feature only when flipped */
    private static void abSwitches() {
        var ab = dev.lull.bots.BotLoad.AB;
        ab.put("flushlater", v -> dev.lull.net.NetReactor.flushLater = v);
        ab.put("chunkTicks", v -> dev.lull.optsupport.SpecTicks.chunkTicks = v);
        if (Boolean.getBoolean("lab.opt.TrackFast")) {
            ab.put("trackfast", v -> dev.lull.optsupport.TrackFast.active = v);
            dev.lull.bots.BotLoad.WINDOWS.add(new dev.lull.bots.BotLoad.Window() {
                public void start() {}

                public String end(long ticks) { return dev.lull.optsupport.TrackFast.report(); }
            });
        }
        if (Boolean.getBoolean("lab.opt.EarlyAnswers")) {
            ab.put("earlyAnswers", v -> dev.lull.net.EarlyAnswers.active = v);
            dev.lull.bots.BotLoad.WINDOWS.add(new dev.lull.bots.BotLoad.Window() {
                public void start() {
                    dev.lull.net.EarlyAnswers.report();
                }

                public String end(long ticks) {
                    long ns = dev.lull.net.EarlyAnswers.NANOS.sum();
                    return dev.lull.net.EarlyAnswers.report() + String.format(java.util.Locale.ROOT, ", %.3f ms a tick in them (%s)",
                            ticks == 0 ? 0 : ns / 1e6 / ticks, dev.lull.net.EarlyAnswers.active ? "on" : "off");
                }
            });
        }
    }
}
