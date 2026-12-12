package org.embeddedt.embeddium.extras.foundation.embeddium.pages;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.List;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.CyclingControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.SodiumOptionsStorage;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.extras.EmbyConfig;

public class OthersPage extends OptionPage {
   private static final SodiumOptionsStorage mixinsOptionsStorage = new SodiumOptionsStorage();

   public OthersPage() {
      super(org.embeddedt.embeddium.client.gui.options.OptionIdentifier.create("embeddium", "others_page"),
            Component.translatable("sodium.extras.options.others.page"), create());
   }

   private static ImmutableList<OptionGroup> create() {
      List<OptionGroup> groups = new ArrayList<>();
      groups.add(
         OptionGroup.createBuilder()
            .add(
               OptionImpl.createBuilder(EmbyConfig.AttachMode.class, mixinsOptionsStorage)
                  .setName(Component.translatable("sodium.extras.options.others.borderless.attachmode.title"))
                  .setTooltip(Component.translatable("sodium.extras.options.others.borderless.attachmode.desc"))
                  .setControl(
                     option -> new CyclingControl<>(
                        option,
                        EmbyConfig.AttachMode.class,
                        new Component[]{
                           Component.translatable("sodium.extras.options.common.attach"),
                           Component.translatable("sodium.extras.options.common.replace"),
                           Component.translatable("sodium.extras.options.common.off")
                        }
                     )
                  )
                  .setBinding((options, value) -> {
                     EmbyConfig.borderlessAttachModeF11.set(value);
                     EmbyConfig.SPECS.save();
                  }, options -> (EmbyConfig.AttachMode)EmbyConfig.borderlessAttachModeF11.get())
                  .build()
            )
            .add(
               OptionImpl.createBuilder(boolean.class, mixinsOptionsStorage)
                  .setName(Component.translatable("sodium.extras.options.others.languagescreen.fastreload.title"))
                  .setTooltip(Component.translatable("sodium.extras.options.others.languagescreen.fastreload.desc"))
                  .setControl(TickBoxControl::new)
                  .setBinding((options, value) -> {
                     EmbyConfig.fastLanguageReload.set(value);
                     EmbyConfig.SPECS.save();
                     EmbyConfig.fastLanguageReloadCache = value;
                  }, options -> EmbyConfig.fastLanguageReloadCache)
                  .build()
            )
            .build()
      );
      return ImmutableList.copyOf(groups);
   }
}
