package dev.lull.ui;

import dev.lull.merged.compat.CompatConfig;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

/**
 * The "Compatibility" page's rows: the switches of config/sleepium-compat.toml that do something with the installed mods,
 * one group per mod, from assets/sleepium/compat.tsv. The copied code reads them while the game runs, so no restart.
 * Loaded only when Embium is present.
 */
final class CompatRows implements OptionStorage<Map<ForgeConfigSpec.BooleanValue, Boolean>> {
    /** the switches changed on this screen, written on Apply */
    private final Map<ForgeConfigSpec.BooleanValue, Boolean> changed = new LinkedHashMap<>();

    /** one switch of the file, the mod it needs ("" none), the mod that holds its code back ("" none) */
    private record Row(String key, String mod, String heldBy, boolean mayDiffer) {}

    /** the groups for the installed mods; none while the speed-ups are off as a whole */
    List<OptionGroup> groups() {
        Map<String, OptionGroup.Builder> byMod = new LinkedHashMap<>();
        if (CompatConfig.SPEC.isLoaded()) {
            for (Row row : catalogue()) {
                if (!row.mod().isEmpty() && !ModList.get().isLoaded(row.mod())) continue;
                byMod.computeIfAbsent(row.key().substring(0, row.key().indexOf('.')), k -> OptionGroup.createBuilder())
                        .add(option(row));
            }
        }
        return byMod.values().stream().map(OptionGroup.Builder::build).toList();
    }

    private static List<Row> catalogue() {
        List<Row> rows = new ArrayList<>();
        try (InputStream in = CompatRows.class.getResourceAsStream("/assets/sleepium/compat.tsv")) {
            if (in != null) {
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    String[] c = line.split("\t", -1);
                    if (c.length == 4) rows.add(new Row(c[0], c[1], c[2], "d".equals(c[3])));
                }
            }
        } catch (IOException e) {
            System.out.println("[sleep/ui] compat rows: " + e);
        }
        return rows;
    }

    private OptionImpl<Map<ForgeConfigSpec.BooleanValue, Boolean>, Boolean> option(Row row) {
        ForgeConfigSpec.BooleanValue value = CompatConfig.SPEC.getValues().get(row.key());
        ForgeConfigSpec.ValueSpec spec = CompatConfig.SPEC.getSpec().get(row.key());
        boolean held = !row.heldBy().isEmpty() && ModList.get().isLoaded(row.heldBy());
        MutableComponent tip = Component.literal(shortened(spec.getComment())).append("\n")
                .append(Component.translatable(Boolean.TRUE.equals(spec.getDefault()) ? "sleepium.ui.default.on" : "sleepium.ui.default.off"));
        if (row.mayDiffer()) tip.append("\n").append(Component.translatable("sleepium.ui.compat.differs"));
        if (held) tip.append("\n").append(Component.translatable("sleepium.ui.compat.held", row.heldBy()));
        return OptionImpl.createBuilder(boolean.class, this)
                .setName(Component.translatableWithFallback("sleepium.opt.compat." + row.key(), row.key()))
                .setTooltip(tip)
                .setControl(TickBoxControl::new)
                .setBinding((map, on) -> map.put(value, on), map -> map.containsKey(value) ? map.get(value) : value.get())
                .setEnabled(!held)
                .build();
    }

    /** the first two sentences of a setting's comment: the rest belongs to the file */
    private static String shortened(String comment) {
        String[] sentences = comment.trim().split("(?<=\\.)\\s+", 3);
        String text = sentences.length > 1 ? sentences[0] + " " + sentences[1] : sentences[0];
        return text.length() > 320 ? sentences[0] : text;
    }

    @Override
    public Map<ForgeConfigSpec.BooleanValue, Boolean> getData() {
        return changed;
    }

    @Override
    public void save() {
        if (changed.isEmpty()) return;
        changed.forEach(ForgeConfigSpec.BooleanValue::set);
        changed.clear();
        CompatConfig.SPEC.save();
        CompatConfig.bake();
    }
}
