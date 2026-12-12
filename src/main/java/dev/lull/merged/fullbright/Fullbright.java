package dev.lull.merged.fullbright;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.LoadingModList;
import org.lwjgl.glfw.GLFW;

/**
 * Full brightness: the whole world is lit, and the game skips most of its own light work while it is. Off until the
 * player asks for it: G (rebindable in Controls) turns it on and off, and the choice is kept in the HUD's settings file.
 */
public final class Fullbright {
    /** the switch, and no jar of the mod this was merged from beside this one */
    public static final boolean ENABLED = Boolean.getBoolean("lab.merged.fullbright")
            && (LoadingModList.get() == null || LoadingModList.get().getModFileById("optimized_fullbright") == null);

    /** the player's choice */
    public static volatile boolean on = false;

    private static final KeyMapping KEY = new KeyMapping("key.sleepium.fullbright", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.sleepium");

    private Fullbright() {}

    public static void register() {
        if (!ENABLED) return;
        FMLJavaModLoadingContext.get().getModEventBus().addListener(EventPriority.NORMAL, false, RegisterKeyMappingsEvent.class, e -> e.register(KEY));
    }

    /** end of a client tick; true when the key changed the choice */
    public static boolean tick() {
        if (!ENABLED) return false;
        boolean changed = false;
        while (KEY.consumeClick()) {
            on = !on;
            changed = true;
            Minecraft mc = Minecraft.getInstance();
            // chunk meshes carry the light they were built with
            mc.levelRenderer.allChanged();
            if (mc.player != null) mc.player.displayClientMessage(Component.translatable(on ? "sleepium.fullbright.on" : "sleepium.fullbright.off"), true);
        }
        return changed;
    }
}
