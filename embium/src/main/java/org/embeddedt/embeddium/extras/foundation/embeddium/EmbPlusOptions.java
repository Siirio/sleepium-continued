package org.embeddedt.embeddium.extras.foundation.embeddium;

import java.util.List;
import me.jellysquid.mods.sodium.client.gui.SodiumGameOptions;
import me.jellysquid.mods.sodium.client.gui.options.Option;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup.Builder;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlValueFormatter;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.MinecraftOptionsStorage;
import me.jellysquid.mods.sodium.client.gui.options.storage.SodiumOptionsStorage;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.extras.EmbyConfig;

public class EmbPlusOptions {
   public static Option<EmbyConfig.FullScreenMode> getFullscreenOption(MinecraftOptionsStorage options) {
      return OptionImpl.createBuilder(EmbyConfig.FullScreenMode.class, options)
         .setName(Component.translatable("sodium.extras.options.screen.title"))
         .setTooltip(Component.translatable("sodium.extras.options.screen.desc"))
         .setControl(
            opt -> new CyclingControl<>(
               opt,
               EmbyConfig.FullScreenMode.class,
               new Component[]{
                  Component.translatable("sodium.extras.options.screen.windowed"),
                  Component.translatable("sodium.extras.options.screen.borderless"),
                  Component.translatable("options.fullscreen")
               }
            )
         )
         .setBinding(EmbyConfig::setFullScreenMode, opts -> (EmbyConfig.FullScreenMode)EmbyConfig.fullScreen.get())
         .build();
   }

   public static void setFPSOptions(List<OptionGroup> groups, SodiumOptionsStorage sodiumOpts) {
      Builder builder = OptionGroup.createBuilder();
      builder.add(
         OptionImpl.createBuilder(EmbyConfig.FPSDisplayMode.class, sodiumOpts)
            .setName(Component.translatable("sodium.extras.options.displayfps.title"))
            .setTooltip(Component.translatable("sodium.extras.options.displayfps.desc"))
            .setControl(
               option -> new CyclingControl<>(
                  option,
                  EmbyConfig.FPSDisplayMode.class,
                  new Component[]{
                     Component.translatable("sodium.extras.options.common.off"),
                     Component.translatable("sodium.extras.options.common.simple"),
                     Component.translatable("sodium.extras.options.common.advanced")
                  }
               )
            )
            .setBinding((opts, value) -> {
               EmbyConfig.fpsDisplayMode.set(value);
               EmbyConfig.SPECS.save();
            }, opts -> (EmbyConfig.FPSDisplayMode)EmbyConfig.fpsDisplayMode.get())
            .setImpact(OptionImpact.LOW)
            .build()
      );
      builder.add(
         OptionImpl.createBuilder(EmbyConfig.FPSDisplaySystemMode.class, sodiumOpts)
            .setName(Component.translatable("sodium.extras.options.displayfps.system.title"))
            .setTooltip(Component.translatable("sodium.extras.options.displayfps.system.desc"))
            .setControl(
               option -> new CyclingControl<>(
                  option,
                  EmbyConfig.FPSDisplaySystemMode.class,
                  new Component[]{
                     Component.translatable("sodium.extras.options.common.off"),
                     Component.translatable("sodium.extras.options.common.on"),
                     Component.translatable("sodium.extras.options.displayfps.system.gpu"),
                     Component.translatable("sodium.extras.options.displayfps.system.ram")
                  }
               )
            )
            .setBinding((options, value) -> {
               EmbyConfig.fpsDisplaySystemMode.set(value);
               EmbyConfig.SPECS.save();
            }, options -> (EmbyConfig.FPSDisplaySystemMode)EmbyConfig.fpsDisplaySystemMode.get())
            .build()
      );
      Component[] components = new Component[EmbyConfig.FPSDisplayGravity.values().length];

      for (int i = 0; i < components.length; i++) {
         components[i] = Component.translatable("sodium.extras.options.displayfps.gravity." + EmbyConfig.FPSDisplayGravity.values()[i].name().toLowerCase());
      }

      builder.add(
         OptionImpl.createBuilder(EmbyConfig.FPSDisplayGravity.class, sodiumOpts)
            .setName(Component.translatable("sodium.extras.options.displayfps.gravity.title"))
            .setTooltip(Component.translatable("sodium.extras.options.displayfps.gravity.desc"))
            .setControl(option -> new CyclingControl<>(option, EmbyConfig.FPSDisplayGravity.class, components))
            .setBinding((opts, value) -> {
               EmbyConfig.fpsDisplayGravity.set(value);
               EmbyConfig.SPECS.save();
            }, opts -> (EmbyConfig.FPSDisplayGravity)EmbyConfig.fpsDisplayGravity.get())
            .build()
      );
      builder.add(
         OptionImpl.createBuilder(int.class, sodiumOpts)
            .setName(Component.translatable("sodium.extras.options.displayfps.margin.title"))
            .setTooltip(Component.translatable("sodium.extras.options.displayfps.margin.desc"))
            .setControl(option -> new SliderControl(option, 4, 64, 1, v -> Component.literal(v + "px")))
            .setImpact(OptionImpact.LOW)
            .setBinding((opts, value) -> {
               EmbyConfig.fpsDisplayMargin.set(value);
               EmbyConfig.SPECS.save();
               EmbyConfig.fpsDisplayMarginCache = value;
            }, opts -> EmbyConfig.fpsDisplayMarginCache)
            .build()
      );
      builder.add(
         OptionImpl.createBuilder(boolean.class, sodiumOpts)
            .setName(Component.translatable("sodium.extras.options.displayfps.shadow.title"))
            .setTooltip(Component.translatable("sodium.extras.options.displayfps.shadow.desc"))
            .setControl(TickBoxControl::new)
            .setBinding((options, value) -> {
               EmbyConfig.fpsDisplayShadow.set(value);
               EmbyConfig.SPECS.save();
               EmbyConfig.fpsDisplayShadowCache = value;
            }, options -> EmbyConfig.fpsDisplayShadowCache)
            .build()
      );
      groups.add(builder.build());
   }

   public static void setQualityPlusOptions(List<OptionGroup> groups, SodiumOptionsStorage sodiumOpts) {
      OptionImpl<SodiumGameOptions, Boolean> fog = OptionImpl.createBuilder(boolean.class, sodiumOpts)
         .setName(Component.translatable("sodium.extras.options.fog.title"))
         .setTooltip(Component.translatable("sodium.extras.options.fog.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.fog.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.fogCache = value;
         }, options -> EmbyConfig.fogCache)
         .setImpact(OptionImpact.LOW)
         .build();
      OptionImpl<SodiumGameOptions, EmbyConfig.ChunkFadeSpeed> fadeInQuality = OptionImpl.createBuilder(EmbyConfig.ChunkFadeSpeed.class, sodiumOpts)
         .setName(Component.translatable("sodium.extras.options.fadein.title"))
         .setTooltip(Component.translatable("sodium.extras.options.fadein.desc"))
         .setControl(
            option -> new CyclingControl<>(
               option,
               EmbyConfig.ChunkFadeSpeed.class,
               new Component[]{Component.translatable("options.off"), Component.translatable("options.graphics.fast"), Component.translatable("options.graphics.fancy")}
            )
         )
         .setBinding((opts, value) -> {
            EmbyConfig.chunkFadeSpeed.set(value);
            EmbyConfig.SPECS.save();
         }, opts -> (EmbyConfig.ChunkFadeSpeed)EmbyConfig.chunkFadeSpeed.get())
         .setImpact(OptionImpact.LOW)
         .setEnabled(false)
         .build();
      groups.add(OptionGroup.createBuilder().add(fog).add(fadeInQuality).build());
      OptionImpl<SodiumGameOptions, Integer> cloudHeight = OptionImpl.createBuilder(int.class, sodiumOpts)
         .setName(Component.translatable("sodium.extras.options.clouds.height.title"))
         .setTooltip(Component.translatable("sodium.extras.options.clouds.height.desc"))
         .setControl(option -> new SliderControl(option, 64, 364, 4, ControlValueFormatter.biomeBlend()))
         .setBinding((options, value) -> {
            EmbyConfig.cloudsHeight.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.cloudsHeightCache = value;
         }, options -> EmbyConfig.cloudsHeightCache)
         .build();
      groups.add(OptionGroup.createBuilder().add(cloudHeight).build());
   }

   public static void setPerformanceOptions(List<OptionGroup> groups, SodiumOptionsStorage sodiumOpts) {
      Builder builder = OptionGroup.createBuilder();
      OptionImpl<SodiumGameOptions, Boolean> fontShadow = OptionImpl.createBuilder(boolean.class, sodiumOpts)
         .setName(Component.translatable("sodium.extras.options.fontshadow.title"))
         .setTooltip(Component.translatable("sodium.extras.options.fontshadow.desc"))
         .setControl(TickBoxControl::new)
         .setBinding((options, value) -> {
            EmbyConfig.fontShadows.set(value);
            EmbyConfig.SPECS.save();
            EmbyConfig.fontShadowsCache = value;
         }, options -> EmbyConfig.fontShadowsCache)
         .setImpact(OptionImpact.VARIES)
         .build();
      builder.add(fontShadow);
      groups.add(builder.build());
   }
}
