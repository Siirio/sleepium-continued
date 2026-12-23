package dev.lull.optsupport.adaptive;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;

public final class ClientLifecycle {
    private ClientLifecycle() {
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        VisibilityCache.clear();
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) VisibilityCache.remove(event.getEntity());
    }

    public static final class Resources {
        private Resources() {
        }

        @SubscribeEvent
        public static void register(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) resources -> {
                VisibilityCache.clear();
                CompatibilityPolicy.reload();
            });
        }

        @SubscribeEvent
        public static void config(ModConfigEvent event) {
            if (event.getConfig().getSpec() == JEMConfig.SPEC && event instanceof ModConfigEvent.Reloading) {
                Minecraft.getInstance().execute(() -> {
                    VisibilityCache.clear();
                    CompatibilityPolicy.reload();
                });
            }
        }
    }
}
