package org.embeddedt.embeddium.extras.foundation.embeddium.pages;

import java.util.List;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.network.chat.Component;
import org.embeddedt.embeddium.extras.bakedbe.config.Option;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;

/** The switches of the block entity baking: whether it runs, which blocks it draws, and their smooth shading. */
final class BakedBlockEntitiesGroups {
   /** saving writes the file and rebuilds what a changed switch needs rebuilt */
   private static final OptionStorage<Void> STORAGE = new OptionStorage<>() {
      @Override
      public Void getData() {
         return null;
      }

      @Override
      public void save() {
         SettingsManager.saveSettings();
      }
   };

   private BakedBlockEntitiesGroups() {}

   static List<OptionGroup> create() {
      return List.of(
            group(row("enabled", SettingsManager.MOD_TOGGLE), row("models", SettingsManager.MODEL_OPTIMIZATION),
                  row("sign_text_culling", SettingsManager.SIGN_TEXT_CULLING), row("custom_skulls", SettingsManager.CUSTOM_SKULLS),
                  row("emf", SettingsManager.EMF_COMPAT)),
            group(row("chests", SettingsManager.OPTIMISED_CHESTS), row("signs", SettingsManager.OPTIMISED_SIGNS),
                  row("banners", SettingsManager.OPTIMISED_BANNERS), row("beds", SettingsManager.OPTIMISED_BEDS),
                  row("shulker_boxes", SettingsManager.OPTIMISED_SHULKER_BOXES), row("skulls", SettingsManager.OPTIMISED_SKULLS),
                  row("bells", SettingsManager.OPTIMISED_BELLS), row("decorated_pots", SettingsManager.OPTIMISED_DECORATED_POTS),
                  row("lecterns", SettingsManager.OPTIMISED_LECTERNS), row("campfires", SettingsManager.OPTIMISED_CAMPFIRES),
                  row("beacons", SettingsManager.OPTIMISED_BEACONS), row("spawners", SettingsManager.OPTIMISED_SPAWNERS),
                  row("brushables", SettingsManager.OPTIMISED_BRUSHABLES)),
            group(row("chest_shading", SettingsManager.CHEST_AMBIENT_OCCLUSION), row("sign_shading", SettingsManager.SIGN_AMBIENT_OCCLUSION),
                  row("banner_shading", SettingsManager.BANNER_AMBIENT_OCCLUSION), row("bed_shading", SettingsManager.BED_AMBIENT_OCCLUSION),
                  row("shulker_box_shading", SettingsManager.SHULKER_BOX_AMBIENT_OCCLUSION),
                  row("skull_shading", SettingsManager.SKULL_AMBIENT_OCCLUSION), row("bell_shading", SettingsManager.BELL_AMBIENT_OCCLUSION),
                  row("decorated_pot_shading", SettingsManager.DECORATED_POT_AMBIENT_OCCLUSION)));
   }

   private static OptionGroup group(OptionImpl<?, ?>... rows) {
      var builder = OptionGroup.createBuilder();
      for (OptionImpl<?, ?> row : rows) {
         builder.add(row);
      }
      return builder.build();
   }

   private static OptionImpl<Void, Boolean> row(String key, Option<Boolean> option) {
      return OptionImpl.createBuilder(boolean.class, STORAGE)
            .setName(Component.translatable("embeddium.options.baked_blocks." + key + ".name"))
            .setTooltip(Component.translatable("embeddium.options.baked_blocks." + key + ".tooltip"))
            .setControl(TickBoxControl::new)
            .setBinding((data, value) -> option.setValue(value), data -> option.getValue())
            .build();
   }
}
