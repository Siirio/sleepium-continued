package org.embeddedt.embeddium.extras.bakedbe;

import com.mojang.logging.LogUtils;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.embeddedt.embeddium.extras.bakedbe.compat.ModCompat;
import org.embeddedt.embeddium.extras.bakedbe.model.BlockEntityStateModel;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.resources.loader.SkullPackLoader;
import org.slf4j.Logger;

/**
 * Chests, signs, banners, beds and the like drawn as part of the terrain while they stand still, and by their own
 * renderer only while they move. Ported from Optimized Block Entities 1.2.16 (maDU59_, LGPL-3.0-or-later).
 */
public final class BakedBlockEntities {
    public static final String NAMESPACE = "embeddium";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final BlockEntityStateModel EMPTY_BAKED_MODEL = new BlockEntityStateModel();
    public static final ModelLayerLocation EMPTY_MODEL_LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.tryBuild(NAMESPACE, "empty_model_layer"), "empty_model_layer");

    private BakedBlockEntities() {}

    /** client only, from the mod's constructor */
    public static void init(IEventBus modBus) {
        if (!BakedBlockEntitiesGate.active()) return;
        Registry.init();
        modBus.addListener((FMLLoadCompleteEvent event) -> ModCompat.init());
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new SkullPackLoader()));
    }
}
