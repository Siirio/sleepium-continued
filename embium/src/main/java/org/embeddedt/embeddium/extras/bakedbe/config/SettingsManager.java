package org.embeddedt.embeddium.extras.bakedbe.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.compat.ModCompat;
import org.embeddedt.embeddium.extras.bakedbe.platform.PlatformHelper;
import org.embeddedt.embeddium.extras.bakedbe.resources.ResourceUtil;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;

public class SettingsManager {
   public static Map<String, Option<?>> ALL_OPTIONS = new HashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path CONFIG_PATH = PlatformHelper.getConfigDir().resolve("embeddium-baked-blocks.json");
   private static Map<String, String> loadedSettings = loadSettings();
   private static final Runnable EMPTY_ACTION = () -> {};
   private static final Runnable RELOAD_RESOURCES_ACTION = () -> {
      ResourceUtil.clearCache();
      Minecraft.getInstance().levelRenderer.allChanged();
   };
   private static final Runnable RELOAD_CHUNKS_ACTION = () -> {
      Minecraft.getInstance().levelRenderer.allChanged();
   };
   private static final boolean isIncompatible = ModCompat.isIncompatibilityDetected();
   public static Option<Boolean> MOD_TOGGLE = loadOptionWithDefaults("mod_toggle", "embeddium.options.baked_blocks.mod_toggle", true, RELOAD_RESOURCES_ACTION);
   public static Option<Boolean> EMF_COMPAT = loadOptionWithDefaults("emf_compat", "embeddium.options.baked_blocks.emf_compat", true, RELOAD_RESOURCES_ACTION);
   public static Option<Boolean> MODEL_OPTIMIZATION = loadOptionWithDefaults(
      "optimized_models", "embeddium.options.baked_blocks.optimised_models", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_CHESTS = loadOptionWithDefaults(
      "optimized_chest", "embeddium.options.baked_blocks.optimised_chests", !isIncompatible, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> CHEST_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "chest_ambient_occlusion", "embeddium.options.baked_blocks.chest_ao", false, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_BANNERS = loadOptionWithDefaults(
      "optimized_banner", "embeddium.options.baked_blocks.optimised_banners", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> BANNER_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "banner_ambient_occlusion", "embeddium.options.baked_blocks.banner_ao", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_SIGNS = loadOptionWithDefaults("optimized_sign", "embeddium.options.baked_blocks.optimised_signs", true, RELOAD_CHUNKS_ACTION);
   public static Option<Boolean> SIGN_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "sign_ambient_occlusion", "embeddium.options.baked_blocks.sign_ao", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> SIGN_TEXT_CULLING = loadOptionWithDefaults("sign_text_culling", "embeddium.options.baked_blocks.sign_text_culling", true, EMPTY_ACTION);
   public static Option<Boolean> OPTIMISED_SHULKER_BOXES = loadOptionWithDefaults(
      "optimized_shulker_box", "embeddium.options.baked_blocks.optimised_shulker_boxes", !isIncompatible, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> SHULKER_BOX_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "shulker_box_ambient_occlusion", "embeddium.options.baked_blocks.shulker_box_ao", false, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_SKULLS = loadOptionWithDefaults("optimized_skull", "embeddium.options.baked_blocks.optimised_skulls", true, RELOAD_CHUNKS_ACTION);
   public static Option<Boolean> SKULL_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "skull_ambient_occlusion", "embeddium.options.baked_blocks.skull_ao", false, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> CUSTOM_SKULLS = loadOptionWithDefaults(
      "built_in_custom_skull", "embeddium.options.baked_blocks.custom_skulls", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_BEDS = loadOptionWithDefaults("optimized_bed", "embeddium.options.baked_blocks.optimised_beds", true, RELOAD_CHUNKS_ACTION);
   public static Option<Boolean> BED_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "bed_ambient_occlusion", "embeddium.options.baked_blocks.bed_ao", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_BELLS = loadOptionWithDefaults(
      "optimized_bell", "embeddium.options.baked_blocks.optimised_bells", !isIncompatible, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> BELL_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "bell_ambient_occlusion", "embeddium.options.baked_blocks.bell_ao", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_DECORATED_POTS = loadOptionWithDefaults(
      "optimized_decorated_pot", "embeddium.options.baked_blocks.optimised_decorated_pots", !isIncompatible, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> DECORATED_POT_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "decorated_pot_ambient_occlusion", "embeddium.options.baked_blocks.decorated_pot_ao", false, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_COPPER_GOLEMS = loadOptionWithDefaults(
      "optimized_copper_golem", "embeddium.options.baked_blocks.optimised_copper_golems", false, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> COPPER_GOLEM_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "copper_golem_ambient_occlusion", "embeddium.options.baked_blocks.copper_golem_ao", true, RELOAD_RESOURCES_ACTION
   );
   public static Option<Boolean> OPTIMISED_SHELVES = loadOptionWithDefaults(
      "optimized_shelf", "embeddium.options.baked_blocks.optimised_shelves", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_LECTERNS = loadOptionWithDefaults(
      "optimized_lectern", "embeddium.options.baked_blocks.optimised_lecterns", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_CAMPFIRES = loadOptionWithDefaults(
      "optimized_campfire", "embeddium.options.baked_blocks.optimised_campfires", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_BEACONS = loadOptionWithDefaults(
      "optimized_beacon", "embeddium.options.baked_blocks.optimised_beacons", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_SPAWNERS = loadOptionWithDefaults(
      "optimized_spawner", "embeddium.options.baked_blocks.optimised_spawners", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_VAULTS = loadOptionWithDefaults("optimized_vault", "embeddium.options.baked_blocks.optimised_vaults", true, RELOAD_CHUNKS_ACTION);
   public static Option<Boolean> OPTIMISED_BRUSHABLES = loadOptionWithDefaults(
      "optimized_brushable", "embeddium.options.baked_blocks.optimised_brushables", true, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> OPTIMISED_CUSHIONS = loadOptionWithDefaults(
      "optimized_cushion", "embeddium.options.baked_blocks.optimised_cushions", !isIncompatible, RELOAD_CHUNKS_ACTION
   );
   public static Option<Boolean> CUSHION_AMBIENT_OCCLUSION = loadOptionWithDefaults(
      "cushion_ambient_occlusion", "embeddium.options.baked_blocks.cushion_ao", false, RELOAD_RESOURCES_ACTION
   );
   public static final Map<String, Option<Boolean>> GROUP_TOGGLE_SETTINGS = Map.ofEntries(
      Map.entry("chest", OPTIMISED_CHESTS),
      Map.entry("banner", OPTIMISED_BANNERS),
      Map.entry("shulker_box", OPTIMISED_SHULKER_BOXES),
      Map.entry("skull", OPTIMISED_SKULLS),
      Map.entry("bell", OPTIMISED_BELLS),
      Map.entry("decorated_pot", OPTIMISED_DECORATED_POTS),
      Map.entry("copper_golem_statue", OPTIMISED_COPPER_GOLEMS),
      Map.entry("sign", OPTIMISED_SIGNS),
      Map.entry("hanging_sign", OPTIMISED_SIGNS),
      Map.entry("bed", OPTIMISED_BEDS)
   );

   public static void saveSettings() {
      Map<String, String> map = toMap(ALL_OPTIONS.values());
      Set<Runnable> actions = new HashSet<>();

      try {
         Files.createDirectories(CONFIG_PATH.getParent());

         try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
            GSON.toJson(map, writer);
         }

         Set<String> allEntries = new HashSet<>();
         allEntries.addAll(map.keySet());
         allEntries.addAll(loadedSettings.keySet());

         for (String key : allEntries) {
            if (!Objects.equals(map.get(key), loadedSettings.get(key)) && ALL_OPTIONS.containsKey(key)) {
               Runnable action = ALL_OPTIONS.get(key).getRunnable();
               if (actions.add(action)) {
                  action.run();
               }
            }
         }

         if (map != null) {
            loadedSettings = map;
         }
      } catch (IOException var8) {
         var8.printStackTrace();
      }
   }

   private static Map<String, String> toMap(Collection<Option<?>> options) {
      Map<String, String> map = new LinkedHashMap<>();

      for (Option<?> option : options) {
         if (option.getValue() != option.getDefaultValue()) {
            map.put(option.getId(), option.getValue().toString());
         }
      }

      return map;
   }

   private static Map<String, String> loadSettings() {
      try {
         Map var3;
         try (Reader reader = Files.newBufferedReader(Files.exists(CONFIG_PATH) ? CONFIG_PATH : CONFIG_PATH.resolveSibling("obe.json"))) {
            Type type = (new TypeToken<Map<String, String>>() {}).getType();
            Map<String, String> map = (Map<String, String>)GSON.fromJson(reader, type);
            var3 = map;
         }

         return var3;
      } catch (Exception var6) {
         BakedBlockEntities.LOGGER.info("[baked blocks] Config file not found or invalid, using default");
         return new HashMap<>();
      }
   }

   private static <T> T getOptionValue(String key, T defaultValue) {
      if (loadedSettings == null || !loadedSettings.containsKey(key)) {
         return null;
      } else if (defaultValue instanceof Enum<?> e) {
         return (T)Enum.valueOf((Class)e.getDeclaringClass(), loadedSettings.get(key));
      } else if (defaultValue instanceof Float) {
         return (T)Float.valueOf(loadedSettings.get(key));
      } else if (defaultValue instanceof Double) {
         return (T)Double.valueOf(loadedSettings.get(key));
      } else if (defaultValue instanceof Integer) {
         return (T)Integer.valueOf(loadedSettings.get(key));
      } else {
         return (T)(defaultValue instanceof Boolean ? Boolean.parseBoolean(loadedSettings.get(key)) : null);
      }
   }

   private static <T> Option<T> loadOptionWithDefaults(String id, String name, T defaultValue, Runnable action) {
      T optionValue = getOptionValue(id, defaultValue);
      if (optionValue == null) {
         optionValue = defaultValue;
      }

      return new Option<>(id, name, name + "_desc", optionValue, defaultValue, action);
   }
}
