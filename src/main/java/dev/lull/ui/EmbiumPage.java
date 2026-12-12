package dev.lull.ui;

import com.google.common.collect.ImmutableList;
import dev.lull.optsupport.SleepConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import me.jellysquid.mods.sodium.client.gui.SodiumOptionsGUI;
import me.jellysquid.mods.sodium.client.gui.options.OptionFlag;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import org.embeddedt.embeddium.api.OptionGUIConstructionEvent;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
import org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen;

/**
 * Sleepium's pages in Embium's video settings, under its own header: one page per area, then "Compatibility" (the
 * speed-ups for other mods, {@link CompatRows}), then "Maybe same as vanilla" with the switches whose result can differ
 * (those are on no other page). The switches of this class are read at start, so each asks for a restart. Loaded only
 * when Embium is present.
 */
public final class EmbiumPage implements OptionStorage<Map<String, Boolean>> {
    /** the switches changed on this screen, written on Apply */
    private final Map<String, Boolean> changed = new TreeMap<>();

    static void register() {
        OptionGUIConstructionEvent.BUS.addListener(event -> new EmbiumPage().pages().forEach(event::addPage));
        if (SHOT != null) MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) shoot();
        });
    }

    /** -Dsleep.ui.shotEmbium=dir: a dev probe - from the title screen, a shot of every video settings page, then quit */
    private static final String SHOT = System.getProperty("sleep.ui.shotEmbium");
    private static int frame, next;

    private static void shoot() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen == null) return;
        frame++;
        String lang = System.getProperty("sleep.ui.lang");
        if (frame == 20 && lang != null) {
            mc.getLanguageManager().setSelected(lang);
            mc.options.languageCode = lang;
            mc.reloadResourcePacks();
        }
        if (frame < 60) return;
        try {
            if (frame == 60) {
                mc.options.guiScale().set(1);
                mc.resizeDisplay();
                mc.setScreen(new SodiumOptionsGUI(mc.screen));
                return;
            }
            if (!(mc.screen instanceof EmbeddiumVideoOptionsScreen screen)) return;
            @SuppressWarnings("unchecked")
            List<OptionPage> pages = (List<OptionPage>) field(screen, "pages");
            if (frame % 20 == 0) {
                if (next >= pages.size()) {
                    mc.stop();
                    return;
                }
                @SuppressWarnings("unchecked")
                var selected = (AtomicReference<Component>) field(screen, "tabFrameSelectedTab");
                selected.set(pages.get(next).getName());
                screen.rebuildUI();
            } else if (frame % 20 == 15 && next < pages.size()) {
                var id = pages.get(next).getId();
                var out = java.nio.file.Path.of(SHOT).resolve(String.format("%02d-%s-%s.png", next, id.getModId(), id.getPath()));
                java.nio.file.Files.createDirectories(out.getParent());
                try (var img = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    img.writeToFile(out);
                }
                System.out.println("[sleep/ui] page " + next + " " + id.getModId() + ":" + id.getPath() + " rows "
                        + pages.get(next).getOptions().size());
                next++;
            }
        } catch (Exception ex) {
            System.out.println("[sleep/ui] shot: " + ex);
            mc.stop();
        }
    }

    private static Object field(Object owner, String name) throws ReflectiveOperationException {
        var f = owner.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }

    private List<OptionPage> pages() {
        List<OptionPage> pages = new ArrayList<>();
        ImmutableList.Builder<OptionGroup> mayDiffer = ImmutableList.builder();
        boolean any = false;
        ImmutableList.Builder<OptionGroup> compat = ImmutableList.builder();
        for (var area : SleepOptions.byGroup().entrySet()) {
            OptionGroup.Builder same = OptionGroup.createBuilder(), differs = OptionGroup.createBuilder();
            int sames = 0, differing = 0;
            for (SleepOptions.Option o : area.getValue()) {
                if (o.mayDiffer()) {
                    differs.add(option(area.getKey(), o));
                    differing++;
                } else {
                    same.add(option(area.getKey(), o));
                    sames++;
                }
            }
            if (sames > 0) {
                // the speed-ups for other mods: their master switch heads the page that lists them
                if (area.getKey().equals("compat")) compat.add(same.build());
                else pages.add(page(area.getKey(), "sleepium.ui.group." + area.getKey(), ImmutableList.of(same.build())));
            }
            if (differing > 0) {
                mayDiffer.add(differs.build());
                any = true;
            }
        }
        compat.addAll(new CompatRows().groups());
        pages.add(page("compat", "sleepium.ui.group.compat", compat.build()));
        if (any) pages.add(page("may_differ", "sleepium.ui.mayDiffer", mayDiffer.build()));
        return pages;
    }

    private static OptionPage page(String path, String nameKey, ImmutableList<OptionGroup> groups) {
        return new OptionPage(OptionIdentifier.create("sleepiumcontinued", path), Component.translatable(nameKey), groups);
    }

    private OptionImpl<Map<String, Boolean>, Boolean> option(String area, SleepOptions.Option o) {
        var tip = (o.mayDiffer() ? Component.translatable(o.labelKey() + ".tip")
                : Component.translatable("sleepium.ui.group." + area).append(": " + o.description())).append("\n")
                .append(Component.translatable(o.byDefault() ? "sleepium.ui.default.on" : "sleepium.ui.default.off"))
                .append(" ").append(Component.translatable("sleepium.ui.needsRestart"));
        if (!o.partOf().isEmpty()) tip.append("\n").append(Component.translatable("sleepium.ui.follows", String.join(", ", o.partOf())));
        return OptionImpl.createBuilder(boolean.class, this)
                .setName(Component.translatableWithFallback(o.labelKey(), o.shortName()))
                .setTooltip(tip)
                .setControl(TickBoxControl::new)
                .setBinding((map, value) -> map.put(o.key(), value), map -> map.containsKey(o.key()) ? map.get(o.key())
                        : Boolean.parseBoolean(System.getProperty(o.partOf().isEmpty() ? o.key() : o.partOf().get(0))))
                .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
                .setEnabled(o.partOf().isEmpty() && !SleepConfig.locked(o.key()))
                .build();
    }

    @Override
    public Map<String, Boolean> getData() {
        return changed;
    }

    @Override
    public void save() {
        Map<String, String> out = new TreeMap<>(SleepConfig.saved());
        changed.forEach((key, value) -> out.put(key, value.toString()));
        SleepConfig.save(out);
        changed.clear();
    }
}
