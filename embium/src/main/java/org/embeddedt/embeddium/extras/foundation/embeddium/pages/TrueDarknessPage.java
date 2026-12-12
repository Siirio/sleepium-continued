package org.embeddedt.embeddium.extras.foundation.embeddium.pages;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import me.jellysquid.mods.sodium.client.gui.SodiumGameOptions;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.SodiumOptionsStorage;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.extras.EmbyConfig;

public class TrueDarknessPage extends OptionPage {
   private static final SodiumOptionsStorage performanceOptionsStorage = new SodiumOptionsStorage();

   public TrueDarknessPage() {
      super(org.embeddedt.embeddium.client.gui.options.OptionIdentifier.create("embeddium", "true_darkness_page"),
            Component.translatable("sodium.extras.options.darkness.page"), create());
   }

   private static ImmutableList<OptionGroup> create() {
      List<OptionGroup> groups = new ArrayList<>();
      OptionImpl<SodiumGameOptions, EmbyConfig.DarknessMode> darknessMode = OptionImpl.createBuilder(EmbyConfig.DarknessMode.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.mode.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.mode.desc"))
         .setControl(
            option -> new CyclingControl<>(
               option,
               EmbyConfig.DarknessMode.class,
               new Component[]{
                  Component.translatable("sodium.extras.options.darkness.mode.pitchblack"),
                  Component.translatable("sodium.extras.options.darkness.mode.reallydark"),
                  Component.translatable("sodium.extras.options.darkness.mode.dark"),
                  Component.translatable("sodium.extras.options.darkness.mode.dim"),
                  Component.translatable("options.off")
               }
            )
         )
         .setBinding((opts, value) -> {
            EmbyConfig.darknessMode.set(value);
            EmbyConfig.SPECS.save();
         }, opts -> (EmbyConfig.DarknessMode)EmbyConfig.darknessMode.get())
         .build();
      OptionImpl<SodiumGameOptions, Boolean> noSkylight = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.noskylight.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.noskylight.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessOnNoSkyLight.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessOnNoSkyLightCache = value;
         }, options -> EmbyConfig.darknessOnNoSkyLightCache)
         .build();
      groups.add(OptionGroup.createBuilder().add(darknessMode).add(noSkylight).build());
      OptionImpl<SodiumGameOptions, Boolean> darknessOtherDim = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.others.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.others.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessByDefault.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessByDefaultCache = value;
         }, options -> EmbyConfig.darknessByDefaultCache)
         .build();
      OptionImpl<SodiumGameOptions, Boolean> darknessOnOverworld = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.overworld.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.overworld.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessOnOverworld.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessOnOverworldCache = value;
         }, options -> EmbyConfig.darknessOnOverworldCache)
         .build();
      OptionImpl<SodiumGameOptions, Boolean> darknessOnNether = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.nether.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.nether.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessOnNether.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessOnNetherCache = value;
         }, options -> EmbyConfig.darknessOnNetherCache)
         .build();
      OptionImpl<SodiumGameOptions, Integer> netherFogBright = OptionImpl.createBuilder(int.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.nether.brightness.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.nether.brightness.desc"))
         .setControl(option -> new SliderControl(option, 0, 100, 1, ControlValueFormatter.percentage()))
         .setBinding((options, current) -> {
            double value = current.intValue() / 100.0;
            EmbyConfig.darknessNetherFogBright.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessNetherFogBrightCache = value;
         }, options -> Math.toIntExact(Math.round(EmbyConfig.darknessNetherFogBrightCache * 100.0)))
         .build();
      OptionImpl<SodiumGameOptions, Boolean> darknessOnEnd = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.end.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.end.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessOnEnd.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessOnEndCache = value;
         }, options -> EmbyConfig.darknessOnEndCache)
         .build();
      OptionImpl<SodiumGameOptions, Integer> endFogBright = OptionImpl.createBuilder(int.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.end.brightness.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.end.brightness.desc"))
         .setControl(option -> new SliderControl(option, 0, 100, 1, ControlValueFormatter.percentage()))
         .setBinding((options, current) -> {
            double value = current.intValue() / 100.0;
            EmbyConfig.darknessEndFogBright.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessEndFogBrightCache = value;
         }, options -> Math.toIntExact(Math.round(EmbyConfig.darknessEndFogBrightCache * 100.0)))
         .build();
      groups.add(OptionGroup.createBuilder().add(darknessOtherDim).add(darknessOnOverworld).build());
      groups.add(OptionGroup.createBuilder().add(darknessOnNether).add(netherFogBright).build());
      groups.add(OptionGroup.createBuilder().add(darknessOnEnd).add(endFogBright).build());
      OptionImpl<SodiumGameOptions, Boolean> blockLightOnly = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.blocklightonly.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.blocklightonly.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessBlockLightOnly.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessBlockLightOnlyCache = value;
         }, options -> EmbyConfig.darknessBlockLightOnlyCache)
         .setEnabled(false)
         .build();
      OptionImpl<SodiumGameOptions, Boolean> affectedByMoonPhase = OptionImpl.createBuilder(boolean.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.moonphase.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.moonphase.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.darknessAffectedByMoonPhase.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessAffectedByMoonPhaseCache = value;
         }, options -> EmbyConfig.darknessAffectedByMoonPhaseCache)
         .build();
      OptionImpl<SodiumGameOptions, Integer> newMoonBright = OptionImpl.createBuilder(int.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.moonphase.fresh.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.moonphase.fresh.desc"))
         .setControl(option -> new SliderControl(option, 0, 100, 1, ControlValueFormatter.percentage()))
         .setBinding((options, current) -> {
            double value = current.intValue() / 100.0;
            EmbyConfig.darknessNewMoonBright.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessNewMoonBrightCache = value;
         }, options -> Math.toIntExact(Math.round(EmbyConfig.darknessNewMoonBrightCache * 100.0)))
         .build();
      OptionImpl<SodiumGameOptions, Integer> fullMoonBright = OptionImpl.createBuilder(int.class, performanceOptionsStorage)
         .setName(Component.translatable("sodium.extras.options.darkness.moonphase.full.title"))
         .setTooltip(Component.translatable("sodium.extras.options.darkness.moonphase.full.desc"))
         .setControl(option -> new SliderControl(option, 0, 100, 1, ControlValueFormatter.percentage()))
         .setBinding((options, current) -> {
            double value = current.intValue() / 100.0;
            EmbyConfig.darknessFullMoonBright.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.darknessFullMoonBrightCache = value;
         }, options -> Math.toIntExact(Math.round(EmbyConfig.darknessFullMoonBrightCache * 100.0)))
         .build();
      groups.add(OptionGroup.createBuilder().add(blockLightOnly).add(affectedByMoonPhase).add(newMoonBright).add(fullMoonBright).build());
      return ImmutableList.copyOf(groups);
   }
}
