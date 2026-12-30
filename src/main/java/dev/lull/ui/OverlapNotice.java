package dev.lull.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModContainer;
import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntitiesGate;

/**
 * Once per launch, on the first world joined: the installed mods whose work Sleepium or Embium already does. Only the
 * mods the READMEs list as fully replaced; the partly replaced ones do more than we do. lab.ui.overlapNotice=false
 * switches it off.
 */
public final class OverlapNotice {
    private static final String[] SLEEPIUM_DOES = {"alternate_current", "alternatecurrent", "biomespy", "clumps",
            "fastfurnace", "fastbench", "fastquit", "fism", "ksyxis", "optimized_fullbright", "structure_layout_optimizer"};
    private static final String[] EMBIUM_DOES = {"sodiumextras", "sodium_extras", "sodium_leaf_culling"};
    /** Optimized Block Entities: Embium does its work unless an add-on is there that Embium has no part for */
    private static final String BLOCK_ENTITIES = "obe";

    private static boolean shown;

    private OverlapNotice() {}

    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        LocalPlayer player = event.getPlayer();
        if (shown || !Boolean.parseBoolean(System.getProperty("lab.ui.overlapNotice", "true"))) return;
        shown = true;
        boolean embium = ModList.get().getModContainerById("embeddium")
                .map(c -> c.getModInfo().getDisplayName().equals("Embium")).orElse(false);
        List<String> found = new ArrayList<>();
        add(found, SLEEPIUM_DOES);
        if (embium) {
            add(found, EMBIUM_DOES);
            if (ModList.get().isLoaded(BLOCK_ENTITIES) && embiumBakesBlockEntities()) add(found, BLOCK_ENTITIES);
        }
        if (found.isEmpty()) return;
        String us = embium ? "Sleepium / Embium" : "Sleepium";
        player.displayClientMessage(Component.translatable("sleepium.overlap.found", us).withStyle(ChatFormatting.YELLOW), false);
        for (String name : found) player.displayClientMessage(Component.literal(" - " + name), false);
        player.displayClientMessage(Component.translatable("sleepium.overlap.advice").withStyle(ChatFormatting.YELLOW), false);
    }

    private static boolean embiumBakesBlockEntities() {
        for (String mod : BakedBlockEntitiesGate.YIELDS_TO) {
            if (!mod.equals(BLOCK_ENTITIES) && ModList.get().isLoaded(mod)) return false;
        }
        return true;
    }

    private static void add(List<String> found, String... modIds) {
        for (String id : modIds) {
            ModList.get().getModContainerById(id).map(ModContainer::getModInfo).ifPresent(i -> found.add(i.getDisplayName()));
        }
    }
}
