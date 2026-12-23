package dev.lull;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/** Sleepium on Minecraft 1.20.1 / Forge: the port's entry point (the engine comes over from ../sleep step by step). */
@Mod(SleepMod.MOD_ID)
public final class SleepMod {
    public static final String MOD_ID = "sleepiumcontinued";
    /** a dev run (not a built jar in a launcher): the tools' old names stay too (/sleep, /sleepclient) */
    public static final boolean DEV = !FMLEnvironment.production;
    static final Logger LOGGER = LogUtils.getLogger();

    public SleepMod() {
        if (FMLEnvironment.dist.isClient()
                && (Boolean.getBoolean("lab.opt.all") || Boolean.getBoolean("lab.opt.EntityOcclusion"))
                && !net.minecraftforge.fml.ModList.get().isLoaded("entityculling")
                && !net.minecraftforge.fml.ModList.get().isLoaded("jem_adaptive_culling")) {
            MinecraftForge.EVENT_BUS.register(dev.lull.optsupport.adaptive.ClientLifecycle.class);
            net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus()
                    .register(dev.lull.optsupport.adaptive.ClientLifecycle.Resources.class);
            net.minecraftforge.fml.ModLoadingContext.get().registerConfig(
                    net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
                    dev.lull.optsupport.adaptive.JEMConfig.SPEC, "sleepium-adaptive-client.toml");
        }
        // the native layer has no Java fallback: switched on, on a platform with a library, it works or the game stops here with the
        // reason; on another platform the hooks are not installed (NativeMixinPlugin) and nothing needs the library
        if (Boolean.getBoolean("lab.native.noise") || Boolean.getBoolean("lab.native.sections")) {
            if (dev.lull.nat.NativeLoader.supportedPlatform()) dev.lull.nat.NativeLoader.require("the enabled native switches");
            else LOGGER.info("sleep: native switches are on but this platform has no library ({} {}): the native hooks are skipped",
                    System.getProperty("os.name"), System.getProperty("os.arch"));
        }
        IEventBus gameBus = MinecraftForge.EVENT_BUS;
        dev.lull.merged.compat.Compat.init(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        // vanilla 1.20.1 race: OctahedralGroup.rotate(Direction) publishes its lazily built rotatedDirections map before
        // filling it, so a second worldgen thread rotating a jigsaw at the same time reads null (NPE in FrontAndTop: "Exception
        // generating new chunk" on a fresh world; parallel structure generation makes it likely). Filled here once, on one
        // thread: the same values vanilla computes, no race left (notes/91).
        for (com.mojang.math.OctahedralGroup g : com.mojang.math.OctahedralGroup.values())
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) g.rotate(d);
        if (Boolean.getBoolean("lab.opt.HeapReturn")) LOGGER.info("sleep: {}", dev.lull.optsupport.HeapReturn.apply());   // memory back to the OS after bursts
        // classes the game loads only while played, learned and preloaded in the background (lab.opt.ClassPreload)
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.server.ServerAboutToStartEvent.class, e -> dev.lull.optsupport.ClassPreload.preload());
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.server.ServerStartedEvent.class, e -> dev.lull.optsupport.ClassPreload.started());
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.server.ServerStoppedEvent.class, e -> dev.lull.optsupport.ClassPreload.stopped());
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.server.ServerStoppedEvent.class, e -> {
            if (dev.lull.optsupport.sleep.SleepEngine.ON)
                LOGGER.info("sleep: {}", dev.lull.optsupport.sleep.SleepEngine.stopped());
        });
        dev.lull.leaks.LeakFixes.register(gameBus);
        dev.lull.optsupport.DuplicateJars.find();   // two Sleepium jars in mods: said in the log (and in the chat on the client)
        gameBus.addListener(UserCommands::register);
        // the Mods page's measurement ends on the server tick
        gameBus.addListener(EventPriority.LOWEST, false, TickEvent.ServerTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.END && dev.lull.optsupport.ModProfile.serverTick() && e.getServer().isDedicatedServer())
                LOGGER.info("[sleep/profile] measured what each mod costs: /sleepium report");
        });
        diagTools(gameBus);
        // the bulk transfer's messages and the coalescing capability: Forge's optional channels (1.21.1: RegisterPayloadHandlersEvent)
        dev.lull.net.BulkPayloads.register();
        gameBus.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.END) dev.lull.net.Bulk.pump(e.getServer());   // 1.21.1: ServerTickEvent.Post
        });
        gameBus.addListener(EventPriority.NORMAL, false, TickEvent.ServerTickEvent.class, e -> {
            if (e.phase == TickEvent.Phase.END) dev.lull.api.Travel.tick();   // 1.21.1: ServerTickEvent.Post
        });
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.class, e -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) dev.lull.net.Bulk.onLogout(sp);
        });
        gameBus.addListener(EventPriority.NORMAL, false, net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p0) dev.lull.net.Coalesce.enable(p0);   // before anything big goes out (mods after it send theirs)
        });
        if (FMLEnvironment.dist.isClient()) {
            dev.lull.ui.SleepUi.register(gameBus);   // the settings screen (mod list, Options)
            // the render cache's frame budget (1.21.1: RenderFrameEvent.Pre; Forge 1.20.1: RenderTickEvent START)
            gameBus.addListener(EventPriority.HIGHEST, false, TickEvent.RenderTickEvent.class, e -> {
                if (e.phase != TickEvent.Phase.START) return;
                dev.lull.optsupport.RenderCache.frame();
                dev.lull.shaders.ShaderPackCompileTest.maybeRun();   // the shaderpack pipeline: a pack requested or prepared over frames
                dev.lull.shaders.ShaderPipeline.loadConfigured();
            });
        }
        System.out.println("[sleep] Sleepium for 1.20.1 / Forge loaded");
    }

    /** the measurement tools, where the jar has them (dev runs, a -Pdiag jar; not the release jar) */
    private static void diagTools(IEventBus gameBus) {
        try {
            Class.forName("dev.lull.DiagTools").getMethod("init", IEventBus.class).invoke(null, gameBus);
        } catch (ClassNotFoundException release) {
            LOGGER.debug("sleep: no measurement tools in this jar");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("sleep: the measurement tools did not start", e);
        }
    }
}
