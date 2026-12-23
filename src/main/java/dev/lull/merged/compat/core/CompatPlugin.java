package dev.lull.merged.compat.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class CompatPlugin implements IMixinConfigPlugin {
   private static final Logger LOGGER = LogManager.getLogger("sleepium/compat");
   private static final Set<String> WARNED_GROUPS = new HashSet<>();
   private static final Map<String, String> GROUP_TO_MODID = Map.ofEntries(
      Map.entry("radium", "radium"),
      Map.entry("curios", "curios"),
      Map.entry("ambientsounds", "ambientsounds"),
      Map.entry("geckolib", "geckolib"),
      Map.entry("fwa", "fwa"),
      Map.entry("oculus", "oculus"),
      Map.entry("citadel", "citadel"),
      Map.entry("xaerominimap", "xaerominimap"),
      Map.entry("terrablender", "terrablender"),
      Map.entry("placebo", "placebo"),
      Map.entry("punchy", "punchy"),
      Map.entry("alltheleaks", "alltheleaks"),
      Map.entry("elysiumapi", "elysium_api"),
      Map.entry("balm", "balm"),
      Map.entry("alexsmobs", "alexsmobs"),
      Map.entry("alexscaves", "alexscaves"),
      Map.entry("architectury", "architectury"),
      Map.entry("cosmeticarmor", "cosmeticarmorreworked"),
      Map.entry("moonlight", "moonlight"),
      Map.entry("witherreincarnated", "witherreincarnated"),
      Map.entry("immersiveweathering", "immersive_weathering"),
      Map.entry("emf", "entity_model_features"),
      Map.entry("etf", "entity_texture_features"),
      Map.entry("modernfix", "modernfix"),
      Map.entry("bettercombat", "bettercombat"),
      Map.entry("xaerolib", "xaerolib"),
      Map.entry("flywheel", "flywheel"),
      Map.entry("cataclysm", "cataclysm"),
      Map.entry("legendarymonsters", "legendary_monsters"),
      Map.entry("xaeroworldmap", "xaeroworldmap"),
      Map.entry("biomeswevegone", "biomeswevegone"),
      Map.entry("distanthorizons", "distanthorizons"),
      Map.entry("skarriermobs", "skarrier_mobs"),
      Map.entry("cnc", "cnc"),
      Map.entry("dynamictrees", "dynamictrees"),
      Map.entry("lithostitched", "lithostitched"),
      Map.entry("celestisynth", "celestisynth"),
      Map.entry("companions", "companions"),
      Map.entry("starcatcher", "starcatcher"),
      Map.entry("neobackports", "neobackports"),
      Map.entry("blessfulled", "blessfulled"),
      Map.entry("sophisticatedbackpacks", "sophisticatedbackpacks"),
      Map.entry("netherexp", "netherexp"),
      Map.entry("lionfishapi", "lionfishapi"),
      Map.entry("chimes", "chimes"),
      Map.entry("audioyt", "audioyt_1_20_1"),
      Map.entry("trials", "trials"),
      Map.entry("farmandcharm", "farm_and_charm"),
      Map.entry("libraryferret", "libraryferret"),
      Map.entry("tomsstorage", "toms_storage"),
      Map.entry("primal", "primal"),
      Map.entry("nostructureoverlap", "nostructureoverlap"),
      Map.entry("blockfactorybosses", "block_factorys_bosses")
   );
   private static final Map<String, Integer> GROUP_MIN_MAJOR = Map.ofEntries(
      
   );
   private static final Map<String, String> GROUP_EXACT_VERSION = Map.ofEntries(
      Map.entry("radium", "0.12.4+git.26c9d8e,0.14.4+git.53d76d5,0.15.0+git.626588c"),
      Map.entry("cataclysm", "3.16,3.31"),
      Map.entry("lionfishapi", "2.8,3.0"),
      Map.entry("immersiveweathering", "1.20.1-2.0.5"),
      Map.entry("witherreincarnated", "1.0.5")
   );
   private static final Map<String, String> GROUP_VERIFIED_VERSION = Map.ofEntries(
      Map.entry("radium", "0.15.0+git.626588c"),
      Map.entry("curios", "5.14.1+1.20.1"),
      Map.entry("geckolib", "4.8.4"),
      Map.entry("fwa", "1.3.9"),
      Map.entry("oculus", "1.8.11"),
      Map.entry("citadel", "2.6.3"),
      Map.entry("xaerominimap", "26.5.0"),
      Map.entry("terrablender", "3.0.1.10"),
      Map.entry("placebo", "8.6.3"),
      Map.entry("punchy", "3.2b"),
      Map.entry("alltheleaks", "1.1.6+1.20.1-forge"),
      Map.entry("elysiumapi", "1.1.3"),
      Map.entry("balm", "7.3.44"),
      Map.entry("alexsmobs", "1.22.9"),
      Map.entry("alexscaves", "2.0.2"),
      Map.entry("architectury", "9.2.14"),
      Map.entry("cosmeticarmor", "1.20.1-v1a"),
      Map.entry("moonlight", "1.20-2.16.39"),
      Map.entry("witherreincarnated", "1.0.5"),
      Map.entry("immersiveweathering", "1.20.1-2.0.5"),
      Map.entry("emf", "3.3.12"),
      Map.entry("etf", "7.2.6"),
      Map.entry("modernfix", "5.27.92+mc1.20.1"),
      Map.entry("bettercombat", "1.9.0+1.20.1"),
      Map.entry("cataclysm", "3.31"),
      Map.entry("xaeroworldmap", "1.46.0"),
      Map.entry("biomeswevegone", "1.8.2"),
      Map.entry("celestisynth", "1.20.1-1.3.4"),
      Map.entry("starcatcher", "3.1.4.6-FORGE-1.20.1"),
      Map.entry("blessfulled", "0.6"),
      Map.entry("sophisticatedbackpacks", "3.26.22.2264"),
      Map.entry("netherexp", "2.3.5"),
      Map.entry("lionfishapi", "3.0"),
      Map.entry("chimes", "2.1.1"),
      Map.entry("audioyt", "1.0.1"),
      Map.entry("trials", "2.3.3"),
      Map.entry("farmandcharm", "1.0.14"),
      Map.entry("libraryferret", "4.0.0"),
      Map.entry("primal", "1.1.6"),
      Map.entry("nostructureoverlap", "1.0")
   );
   private static final Map<String, String[]> MIXIN_MIN_VERSION = Map.ofEntries(
      Map.entry("fwa.MixinFwaAnimationsLookup", new String[]{"fwa", "1.3.8"})
   );
   private static final Map<String, String[]> MIXIN_EXACT_VERSION = Map.ofEntries(
      Map.entry("geckolib.MixinAnimationControllerKeyframes", new String[]{"geckolib", "4.8.4", "4.8.5", "4.8.6"}),
      Map.entry("geckolib.MixinBakedAnimationsAdapterShare", new String[]{"geckolib", "4.8.4", "4.8.5", "4.8.6"}),
      Map.entry("alexscaves.MixinACSkipUnlistedDimensions", new String[]{"alexscaves", "2.0.2"})
   );
   private static final Map<String, String[]> GROUP_CONFLICTS = Map.ofEntries(
      
   );
   private static final Map<String, String[]> MIXIN_CONFLICTS = Map.ofEntries(
      Map.entry("immersiveweathering.MixinAreaCheck", new String[]{"iwt"}),
      Map.entry("immersiveweathering.MixinBlockGrowthHandler", new String[]{"iwt"}),
      Map.entry("terrablender.MixinNamespacedSourceLazy", new String[]{"c2me"}),
      Map.entry("elysiumapi.MixinMultiNoiseBiomeSourceReplacers", new String[]{"terrablender"})
   );
   private static final Map<String, Set<String>> INCOMPATIBLE_MODS = Map.of("bons_and_furious", BonsAndFuriousOverlap.MIXINS);
   private static final Map<String, String> TAKES_EVERYTHING = Map.of(
      "tickweave",
      "runs entity ticks on worker threads and its own mixins are mandatory",
      "vulkanmod",
      "replaces the whole OpenGL renderer and overwrites the methods these patches target"
   );
   private static final Map<String, String[]> MIXIN_REQUIRES = Map.ofEntries(
      Map.entry("elysiumapi.MixinMultiNoiseBiomeSourceTerrablender", new String[]{"terrablender"}),
      Map.entry("citadel.MixinAdvancedModelBoxFastRender", new String[]{"embeddium"}),
      Map.entry("citadel.MixinBasicModelPartFastRender", new String[]{"embeddium"}),
      Map.entry("fwa.MixinFwaFastQuads", new String[]{"embeddium"}),
      Map.entry("lionfishapi.MixinLionfishModelBoxRender", new String[]{"embeddium"})
   );
   private static final Map<String, String[]> MIXIN_ANY_OF = Map.ofEntries(
      Map.entry("elysiumapi.MixinClimateSampler", new String[]{"elysium_api", "alexscaves"})
   );
   /** these hook another mod's mixin, which takes MixinSquared */
   private static final Set<String> NEEDS_MIXINSQUARED = Set.of(
      "alexscaves.MixinACSkipDisabledCaveBiomes",
      "alexscaves.MixinACSkipUnlistedDimensions",
      "alexscaves.MixinAlexsCavesCollideEntities",
      "bettercombat.MixinOffhandOnlyTwoHandedCheck",
      "cataclysm.MixinCataclysmArmPoseEvent",
      "citadel.MixinCitadelFluidRenderEvent",
      "lionfishapi.MixinLionfishFluidCollision",
      "lionfishapi.MixinLionfishFluidRenderEvent",
      "moonlight.MixinMapItemSavedData",
      "immersiveweathering.MixinServerLevelGrowthTick"
   );
   private static final Map<String, Boolean> LOADED_CACHE = new HashMap<>();
   private static final Map<String, Integer> MAJOR_CACHE = new HashMap<>();
   private static final Map<String, String> VERSION_CACHE = new HashMap<>();
   private static final Map<String, Boolean> GROUP_FITS = new HashMap<>();
   private static final Map<String, List<String>> GROUP_MIXINS = new HashMap<>();
   private static final Pattern VERSION_LINE = Pattern.compile("^(\\d+)(?:\\.(\\d+))?");
   private static MixinFitCheck fitCheck;

   public void onLoad(String mixinPackage) {
      loadGroupMixins();
   }

   private static void loadGroupMixins() {
      try {
         label81: {
            try (InputStream in = CompatPlugin.class.getClassLoader().getResourceAsStream("sleepium-compat.mixins.json")) {
               if (in != null) {
                  JsonObject config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                  List<String> sections = new ArrayList<>(List.of("mixins"));
                  sections.add(FMLLoader.getDist().isClient() ? "client" : "server");

                  for (String section : sections) {
                     JsonArray names = config.getAsJsonArray(section);
                     if (names != null) {
                        for (JsonElement name : names) {
                           String mixin = name.getAsString();
                           int separator = mixin.indexOf(46);
                           if (separator > 0) {
                              GROUP_MIXINS.computeIfAbsent(mixin.substring(0, separator), group -> new ArrayList<>()).add(mixin);
                           }
                        }
                     }
                  }
                  break label81;
               }
            }

            return;
         }
      } catch (Throwable var12) {
         LOGGER.warn("Sleepium compat could not read its mixin list, patches will not be checked against installed mod versions", var12);
      }
   }

   private static synchronized boolean groupFits(String group) {
      String modId = GROUP_TO_MODID.get(group);
      if (modId == null) {
         return true;
      } else {
         Boolean cached = GROUP_FITS.get(group);
         if (cached != null) {
            return cached;
         } else {
            boolean fits = true;
            String installed = modVersion(modId);
            String verified = GROUP_VERIFIED_VERSION.get(group);
            if (verified != null && isNewerVersionLine(installed, verified)) {
               LOGGER.warn(
                  "Disabling '{}' optimizations: they were made for '{}' {} and {} is a newer major version, the game keeps running without them",
                  group,
                  modId,
                  verified,
                  installed
               );
               fits = false;
            } else {
               if (fitCheck == null) {
                  fitCheck = new MixinFitCheck("sleepium.refmap.json");
               }

               for (String mixin : GROUP_MIXINS.getOrDefault(group, List.of())) {
                  if (passesGates(mixin, group)) {
                     String problem;
                     try {
                        problem = fitCheck.mismatch("dev.lull.merged.compat.mixin." + mixin);
                     } catch (Throwable var10) {
                        problem = null;
                     }

                     if (problem != null) {
                        LOGGER.warn(
                           "Disabling '{}' optimizations: '{}' {} changed since they were made ({}: {}), the game keeps running without them",
                           group,
                           modId,
                           installed,
                           mixin,
                           problem
                        );
                        fits = false;
                        break;
                     }
                  }
               }
            }

            GROUP_FITS.put(group, fits);
            return fits;
         }
      }
   }

   private static boolean isNewerVersionLine(String installed, String verified) {
      int[] installedLine = versionLine(installed);
      int[] verifiedLine = versionLine(verified);
      if (installedLine != null && verifiedLine != null) {
         return installedLine[0] != verifiedLine[0] ? installedLine[0] > verifiedLine[0] : verifiedLine[0] == 0 && installedLine[1] > verifiedLine[1];
      } else {
         return false;
      }
   }

   private static int[] versionLine(String version) {
      String trimmed = version.replaceFirst("(?i)^(mc|forge-|neoforge-)", "")
         .replaceFirst("(?i)^(mc)?1\\.20(\\.1)?[-+_]", "")
         .replaceFirst("(?i)^(forge|neoforge)[-_]", "")
         .replaceFirst("(?i)^v", "");
      if (trimmed.equals(version) && version.matches("1\\.20(\\.1)?")) {
         return null;
      } else {
         Matcher matcher = VERSION_LINE.matcher(trimmed);
         if (!matcher.find()) {
            return null;
         } else {
            try {
               int major = Integer.parseInt(matcher.group(1));
               int minor = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
               return new int[]{major, minor};
            } catch (NumberFormatException var5) {
               return null;
            }
         }
      }
   }

   public String getRefMapperConfig() {
      return null;
   }

   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      return willApply(mixinClassName);
   }

   /** -Dlab.merged.compat: all of these at once; off beside the mod they come from. */
   private static final boolean ON = Boolean.getBoolean("lab.merged.compat") && !isModPresent("collections_of_optimizations");

   public static boolean willApply(String mixinClassName) {
      if (!ON) {
         return false;
      }

      if (!mixinClassName.startsWith("dev.lull.merged.compat.mixin.")) {
         return true;
      } else {
         String remainder = mixinClassName.substring("dev.lull.merged.compat.mixin.".length());
         int separator = remainder.indexOf(46);
         if (separator < 0) {
            return true;
         } else {
            String group = remainder.substring(0, separator);
            return passesGates(remainder, group) && groupFits(group);
         }
      }
   }

   private static boolean passesGates(String remainder, String group) {
      for (Entry<String, String> takesEverything : TAKES_EVERYTHING.entrySet()) {
         String modId = takesEverything.getKey();
         if (isModPresent(modId)) {
            if (WARNED_GROUPS.add("incompatible:" + modId)) {
               LOGGER.warn(
                  "Disabling every Sleepium compat patch: '{}' {}, so none of these patches can be applied safely next to it",
                  modId,
                  takesEverything.getValue()
               );
            }

            return false;
         }
      }

      for (Entry<String, Set<String>> incompatible : INCOMPATIBLE_MODS.entrySet()) {
         if (incompatible.getValue().contains(remainder) && isModPresent(incompatible.getKey())) {
            if (WARNED_GROUPS.add("incompatible:" + incompatible.getKey())) {
               LOGGER.warn("Disabling the Sleepium compat patches that overlap '{}', it patches the same code", incompatible.getKey());
            }

            return false;
         }
      }

      if (NEEDS_MIXINSQUARED.contains(remainder)
         && CompatPlugin.class.getClassLoader().getResource("com/bawnorton/mixinsquared/api/MixinCanceller.class") == null) {
         return false;
      }

      String[] anyOf = MIXIN_ANY_OF.get(remainder);
      if (anyOf != null) {
         boolean found = false;

         for (String candidate : anyOf) {
            if (isModPresent(candidate)) {
               found = true;
               break;
            }
         }

         if (!found) {
            return false;
         }
      } else {
         String modId = GROUP_TO_MODID.get(group);
         if (modId != null && !isModPresent(modId)) {
            return false;
         }

         Integer minMajor = GROUP_MIN_MAJOR.get(group);
         if (modId != null && minMajor != null && majorVersion(modId) < minMajor) {
            if (WARNED_GROUPS.add(group)) {
               LOGGER.warn(
                  "Disabling '{}' optimizations: installed '{}' version is unsupported{}",
                  group,
                  modId,
                  "iceandfire".equals(modId)
                     ? " (Ice and Fire: Community Edition is not supported - use the original Ice and Fire mod to enable these optimizations)"
                     : ""
               );
            }

            return false;
         }

         String exact = GROUP_EXACT_VERSION.get(group);
         if (modId != null && exact != null && !List.of(exact.split(",")).contains(modVersion(modId))) {
            if (WARNED_GROUPS.add(group)) {
               LOGGER.warn("Disabling '{}' optimizations: they were verified against '{}' {} but {} is installed", group, modId, exact, modVersion(modId));
            }

            return false;
         }
      }

      String[] conflicts = GROUP_CONFLICTS.get(group);
      if (conflicts != null) {
         for (String conflict : conflicts) {
            if (isModPresent(conflict)) {
               return false;
            }
         }
      }

      {
         String[] mixinConflicts = MIXIN_CONFLICTS.get(remainder);
         if (mixinConflicts != null) {
            for (String conflictx : mixinConflicts) {
               if (isModPresent(conflictx)) {
                  return false;
               }
            }
         }

         String[] pinned = MIXIN_EXACT_VERSION.get(remainder);
         if (pinned != null && !Arrays.asList(pinned).subList(1, pinned.length).contains(modVersion(pinned[0]))) {
            if (WARNED_GROUPS.add("pinned:" + remainder)) {
               LOGGER.warn(
                  "Skipping '{}': built for '{}' {}, installed {}",
                  remainder,
                  pinned[0],
                  String.join(" or ", Arrays.asList(pinned).subList(1, pinned.length)),
                  modVersion(pinned[0])
               );
            }

            return false;
         } else {
            String[] minimum = MIXIN_MIN_VERSION.get(remainder);
            if (minimum != null && new DefaultArtifactVersion(modVersion(minimum[0])).compareTo(new DefaultArtifactVersion(minimum[1])) < 0) {
               return false;
            } else {
               String[] required = MIXIN_REQUIRES.get(remainder);
               if (required != null) {
                  for (String dependency : required) {
                     if (!isModPresent(dependency)) {
                        return false;
                     }
                  }
               }

               return true;
            }
         }
      }
   }

   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
      fitCheck = null;
   }

   public List<String> getMixins() {
      return null;
   }

   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
      if ("dev.lull.merged.compat.mixin.elysiumapi.MixinBlockSoundTransformerCache".equals(mixinClassName)) {
         rewireElysiumSoundHandler(targetClass);
      }

      if (mixinClassName.endsWith("HugeMethods") && !"false".equals(System.getProperty("sleep.compat.splitHugeMethods"))) {
         HugeMethodSplitter.split(targetClass);
      }

   }

   private static void rewireElysiumSoundHandler(ClassNode target) {
      String handler = null;

      for (MethodNode method : target.methods) {
         if ((method.access & 8) == 0
            && "(Lnet/minecraft/world/level/block/state/BlockState;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V"
               .equals(method.desc)
            && mergedFrom(method, "net.jadenxgamer.elysium_api.impl.mixin.block.BlockMixin")) {
            handler = method.name;
            method.access = method.access & -7 | 1;
            break;
         }
      }

      if (handler == null) {
         LOGGER.info("Sleepium compat: Elysium sound handler not found in {}, cache stays off", target.name);
      } else {
         List<MethodInsnNode> calls = new ArrayList<>();

         for (MethodNode methodx : target.methods) {
            for (AbstractInsnNode insn : methodx.instructions) {
               if (insn instanceof MethodInsnNode call
                  && call.owner.equals(target.name)
                  && call.name.equals(handler)
                  && call.desc
                     .equals("(Lnet/minecraft/world/level/block/state/BlockState;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V")
                  && (call.getOpcode() == 182 || call.getOpcode() == 183)) {
                  calls.add(call);
               }
            }
         }

         for (MethodNode methodx : target.methods) {
            for (MethodInsnNode call : calls) {
               if (methodx.instructions.contains(call)) {
                  methodx.instructions
                     .set(
                        call,
                        new MethodInsnNode(
                           184,
                           "dev/lull/merged/compat/core/ElysiumSoundTransformers",
                           "dispatch",
                           "(L"
                              + target.name
                              + ";"
                              + "(Lnet/minecraft/world/level/block/state/BlockState;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V"
                                 .substring(1),
                           false
                        )
                     );
               }
            }
         }

         LOGGER.info("Sleepium compat: routed {} Elysium sound handler call(s) through the cache", calls.size());
      }
   }

   private static boolean mergedFrom(MethodNode method, String mixin) {
      return mergedFrom(method.visibleAnnotations, mixin) || mergedFrom(method.invisibleAnnotations, mixin);
   }

   private static boolean mergedFrom(List<AnnotationNode> annotations, String mixin) {
      if (annotations == null) {
         return false;
      } else {
         for (AnnotationNode annotation : annotations) {
            if ("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;".equals(annotation.desc) && annotation.values != null) {
               for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                  if ("mixin".equals(annotation.values.get(i)) && mixin.equals(annotation.values.get(i + 1))) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private static synchronized boolean isModPresent(String modId) {
      Boolean cached = LOADED_CACHE.get(modId);
      if (cached != null) {
         return cached;
      } else {
         boolean present;
         try {
            present = LoadingModList.get().getModFileById(modId) != null;
         } catch (Throwable var4) {
            present = false;
         }

         LOADED_CACHE.put(modId, present);
         return present;
      }
   }

   private static synchronized int majorVersion(String modId) {
      Integer cached = MAJOR_CACHE.get(modId);
      if (cached != null) {
         return cached;
      } else {
         int major = Integer.MAX_VALUE;
         String version = modVersion(modId);
         int end = 0;

         while (end < version.length() && Character.isDigit(version.charAt(end))) {
            end++;
         }

         if (end > 0) {
            major = Integer.parseInt(version.substring(0, Math.min(end, 9)));
         }

         MAJOR_CACHE.put(modId, major);
         return major;
      }
   }

   private static synchronized String modVersion(String modId) {
      String cached = VERSION_CACHE.get(modId);
      if (cached != null) {
         return cached;
      } else {
         String version = "";

         try {
            ModFileInfo modFile = LoadingModList.get().getModFileById(modId);
            if (modFile != null) {
               for (IModInfo mod : modFile.getMods()) {
                  if (mod.getModId().equals(modId)) {
                     version = mod.getVersion().toString();
                     break;
                  }
               }
            }
         } catch (Throwable var6) {
         }

         VERSION_CACHE.put(modId, version);
         return version;
      }
   }
}
