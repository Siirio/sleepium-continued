package dev.lull.merged.fastquit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Worlds that were left and are still being saved by their servers. Whatever needs a world folder, and the game
 * closing, waits for all of them first, so there is never a second server beside a saving one.
 */
public final class SavingWorlds {
    private static final int BACKGROUND_PRIORITY = 2;
    private static final Map<IntegratedServer, Path> SAVING = new ConcurrentHashMap<>();

    private SavingWorlds() {}

    public static void leave(IntegratedServer server) {
        SAVING.put(server, folder(server.getWorldPath(LevelResource.ROOT)));
        server.getRunningThread().setPriority(BACKGROUND_PRIORITY);
    }

    /** called by the server thread when it has saved and closed its world */
    public static void finished(IntegratedServer server) {
        if (SAVING.remove(server) == null) return;
        String name = server.getWorldData().getLevelName();
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> minecraft.getToasts().addToast(new SystemToast(SystemToast.SystemToastIds.WORLD_BACKUP,
                Component.translatable("sleepium.fastquit.saved"), Component.literal(name))));
    }

    public static boolean isSaving(Path world) {
        Path wanted = folder(world);
        return SAVING.entrySet().stream().anyMatch(e -> !e.getKey().isShutdown() && e.getValue().equals(wanted));
    }

    private static boolean busy() {
        return SAVING.keySet().stream().anyMatch(server -> !server.isShutdown());
    }

    public static void waitForAll() {
        if (!busy() || SAVING.keySet().stream().anyMatch(server -> server.getRunningThread() == Thread.currentThread())) return;
        for (IntegratedServer server : SAVING.keySet()) server.getRunningThread().setPriority(Thread.NORM_PRIORITY);
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) {
            join();
            return;
        }
        Screen before = minecraft.screen;
        minecraft.setScreen(new GenericDirtMessageScreen(Component.translatable("sleepium.fastquit.waiting")));
        // frames keep running: the saving server may be waiting for a task on this thread
        while (busy()) ((FrameRunner) minecraft).sleep$frame();
        minecraft.forceSetScreen(before);
    }

    /** the game is closing or crashing: nothing may end before the worlds are on disk */
    public static void exit() {
        try {
            waitForAll();
        } catch (Throwable error) {
            join();
        }
    }

    private static void join() {
        for (IntegratedServer server : SAVING.keySet()) {
            try {
                server.getRunningThread().join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static Path folder(Path path) {
        return path.toAbsolutePath().normalize();
    }
}
