package org.embeddedt.embeddium.extras;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.embeddedt.embeddium.extras.foundation.fps.FpsHistory;

/**
 * Sodium Extras 1.0.7 (toni; LGPL as its mod file declares, MIT in its repository), part of Embium. Its settings stay
 * in the file it used, config/sodiumextras-client.toml.
 */
public final class SodiumExtras {
    public static final Logger LOGGER = LogManager.getLogger("SodiumExtras");
    public static final FpsHistory fpsHistory = new FpsHistory();

    private SodiumExtras() {}

    /** false when the separate mod is installed: it does this work then */
    public static boolean active() {
        return FMLLoader.getLoadingModList().getModFileById("sodiumextras") == null;
    }

    public static void init() {
        if (active()) ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, EmbyConfig.SPECS, "sodiumextras-client.toml");
    }
}
