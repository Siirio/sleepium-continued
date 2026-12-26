package dev.lull.merged.compat;

import dev.lull.merged.compat.core.AmbientBiomeMatchCache;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.common.MinecraftForge;
import dev.lull.merged.compat.core.CameraShakeScanCache;
import dev.lull.merged.compat.core.ClientLevelRelease;
import dev.lull.merged.compat.core.ClientTickStamp;
import dev.lull.merged.compat.core.CurioPresenceCache;
import dev.lull.merged.compat.core.CuriosSlotCache;
import dev.lull.merged.compat.core.ElysiumSoundTransformers;
import dev.lull.merged.compat.core.EtfWarm;
import dev.lull.merged.compat.core.FlywheelWarm;
import dev.lull.merged.compat.core.LeakTrackerPruner;
import dev.lull.merged.compat.core.RenderFixLog;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Speed-ups for other mods, taken from Collections of Optimizations (LGPL-3.0, see NOTICE.md): the parts for mods the
 * target pack runs. -Dlab.merged.compat=false turns all of them off, config/sleepium-compat.toml each one.
 */
public final class Compat {

    private Compat() {
    }

    public static void init(IEventBus modBus) {
        if (!Boolean.getBoolean("lab.merged.compat") || ModList.get().isLoaded("collections_of_optimizations")) return;
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CompatConfig.SPEC, "sleepium-compat.toml");
        modBus.addListener(CompatConfig::onLoad);
        modBus.addListener(CompatConfig::onReload);
        ModList mods = ModList.get();
        if (mods.isLoaded("alltheleaks")) LeakTrackerPruner.register();
        if (mods.isLoaded("elysium_api")) ElysiumSoundTransformers.register();
        if (mods.isLoaded("curios")) {
            CuriosSlotCache.register();
            CurioPresenceCache.register();
        }
        ClientTickStamp.register();
        CameraShakeScanCache.register();
        ClientLevelRelease.register();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            if (mods.getModContainerById("flywheel").filter(mod -> mod.getModInfo().getVersion().getMajorVersion() >= 1).isPresent()) {
                FlywheelWarm.register();
            }
            if (mods.isLoaded("entity_texture_features")) EtfWarm.register();
            RenderFixLog.register(modBus);
            if (mods.isLoaded("ambientsounds")) {
               MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> AmbientBiomeMatchCache.clear());
            }
        }
    }
}
