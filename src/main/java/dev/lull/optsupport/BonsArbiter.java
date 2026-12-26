package dev.lull.optsupport;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.LoadingModList;

import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

/**
 * Who runs where Sleepium and the bundled Bons and Furious patch the same place, one rule per mixin:
 * <ul>
 * <li>THEIRS: our mixin is left out while their switch really applies (their Guards.decide, asked at mixin time);</li>
 * <li>OURS: their mixin class is cancelled (BonsCanceller), only when our replacement really applies;</li>
 * <li>COEXIST: both apply; the engine's yield check does not count theirs;</li>
 * <li>anything else: both, each with its own gates.</li>
 * </ul>
 * If their switches cannot be read, our arbitrated mixins stay out, nothing of theirs is cancelled, and one line says so.
 * Their config file is never written by us.
 */
public final class BonsArbiter {
    private BonsArbiter() {}

    private static final String THEIRS_PREFIX = "bons.furious.mixin.";
    private static final String COMPAT = "dev.lull.merged.compat.mixin.";
    private static final String NATIVE = "dev.lull.nat.mixin.";

    /** our compat mixin -> their switches: ours is left out while any of them applies (both together could not load, or is pure duplicate work) */
    private static final Map<String, List<String>> THEIRS = new HashMap<>();

    static {
        theirs("bettercombat.MixinOffhandOnlyTwoHandedCheck", "bettercombat_offhand_lookup");
        theirs("bettercombat.MixinWeaponRegistry", "bettercombat_weapon_attributes_memo");
        theirs("curios.MixinCuriosProviderForeignCapability", "curios_foreign_capability_fast_path");
        theirs("distanthorizons.MixinDhSharedApi", "distanthorizons_world_change_biome_reset");
        theirs("dynamictrees.MixinDTBoundedRapidRot", "dynamictrees_rot_cycle_guard");
        theirs("elysiumapi.MixinClimateSampler", "vanilla_climate_sample_repeat", "vanilla_climate_sample_xz_parts");
        theirs("legendarymonsters.MixinLegendaryMonstersCameraEvents", "legendary_monsters_camera_null_guard");
        theirs("legendarymonsters.MixinLegendaryMonstersShakeScan", "legendary_monsters_shake_scan_presence_gate");
        theirs("modernfix.MixinModelBakeLocationOrder", "modernfix_bake_location_order");
        theirs("moonlight.MixinMapItemSavedData", "moonlight_empty_marker_refresh_skip");
        theirs("netherexp.MixinJneAntidoteItem", "netherexp_antidote_effect_guard");
        theirs("terrablender.MixinNamespacedSourceLazy", "terrablender_lazy_namespace_rules");
        theirs("terrablender.MixinNamespacedRule", "terrablender_namespace_rule_memo");
        theirs("alexsmobs.MixinCrowAvoidPumpkinsPrecheck", "alexsmobs_crow_scan_palette_check");
        theirs("ambientsounds.MixinBiomeArea", "ambientsounds_biome_match_cache");
        theirs("biomeswevegone.MixinNoiseBasedChunkGeneratorSurfaceRegion", "biomeswevegone_foreign_chunk_skip");
        theirs("biomeswevegone.MixinCragGardenExtension", "biomeswevegone_foreign_chunk_skip");
        theirs("biomeswevegone.MixinBasaltBarreraExtension", "biomeswevegone_foreign_chunk_skip");
        theirs("geckolib.MixinEasingTypePrimitive", "geckolib_primitive_easing");
        theirs("geckolib.MixinBakedGeoModel", "geckolib_bone_lookup_memo");
        theirs("alexscaves.MixinMagnetUtilSingleQuery", "alexscaves_magnet_query");
        theirs("placebo.MixinPlaceboEventFactory", "placebo_enchantment_event_skip");
        theirs("architectury.MixinEventFactoryDispatch", "architectury_event_dispatch");
        theirs("lionfishapi.MixinLionfishBoxRotation", "lionfishapi_box_rotation_reuse");
        theirs("lionfishapi.MixinLionfishPartsCache", "lionfish_model_parts");
        theirs("lionfishapi.MixinLionfishDescendantCache", "lionfish_model_parts");
        theirs("lionfishapi.MixinLionfishModelAnimator", "lionfish_model_animator");
        theirs("flywheel.MixinParallelTaskExecutor", "flywheel_worker_parking");
        theirs("flywheel.MixinParallelTaskExecutorWorker", "flywheel_worker_parking");
        theirs("xaeroworldmap.MixinRegionTextureUnpackPbo", "xaeroworldmap_unpack_pbo_orphan");
        theirs("xaeroworldmap.MixinRegionTextureLazyHeights", "xaeroworldmap_lazy_tile_heights");
        theirs("xaeroworldmap.MixinMapProcessorUploadBudget", "xaeroworldmap_upload_headroom");
        theirs("emf.MixinEmfParserCharIterator", "emf_plain_char_reader");
        theirs("emf.MixinEmfMethodCharIterator", "emf_plain_char_reader");
        theirs("cataclysm.MixinCataclysmAshenBreathScan", "cataclysm_area_attack_scans");
        theirs("cataclysm.MixinCataclysmMiniAbyssBlast", "cataclysm_beam_client_scans");
    }

    private static void theirs(String ours, String... keys) {
        THEIRS.put(ours, List.of(keys));
    }

    /** our compat mixin that covers two of their switches and composes with either: left out only while both apply */
    private static final Map<String, List<String>> THEIRS_WHEN_ALL = Map.of("netherexp.MixinJneTreacherousCandle",
            List.of("netherexp_candle_player_scan_lean", "netherexp_candle_effect_refresh_half"));

    /** our replacement of one of their mixins: our mixin, its target, and the gates of ours that need no other mod's mixins */
    private record Ours(String mixin, String target, BooleanSupplier gate) {}

    private static final Map<String, Ours> OURS = new HashMap<>();   // their mixin (after bons.furious.mixin.) -> ours

    static {
        compat("curios.CurioInventoryWrapperMixin", "curios.MixinCurioInventoryCachedPurge",
                "top.theillusivec4.curios.common.capability.CurioInventoryCapability$CurioInventoryWrapper", "curios", "reconcileCachedSlotModifiers");
        compat("curios_c2.SlotUuidMapMixin", "curios.MixinCuriosUuidCache",
                "top.theillusivec4.curios.mixin.CuriosImplMixinHooks", "curios", "threadSafeCaches");
        compat("curios_c2.SlotAttributeMapMixin", "curios.MixinSlotAttributeCache",
                "top.theillusivec4.curios.api.SlotAttribute", "curios", "threadSafeCaches");
        compat("geckolib.AnimationControllerMixin", "geckolib.MixinAnimationControllerKeyframes",
                "software.bernie.geckolib.core.animation.AnimationController", "geckolib", "keyframeLocals");
        compat("alexscaves.RareBiomeColumnMixin", "alexscaves.MixinACBiomeRarity",
                "com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity", "alexscaves", "memoRareBiomeQuads");

        opt("radium_compat.PoiChunkSectionsMixin", "PoiColumnMixin", "PoiColumnMixin",
                "net.minecraft.world.entity.ai.village.poi.PoiManager");
        opt("vanilla_climate_distance.ClimateDistanceVanillaSiteMixin", "ClimateSearchMixin", "ClimateSearchMixin",
                "net.minecraft.world.level.biome.Climate$ParameterList");
        for (String part : new String[] {"ChunkMap", "DistanceManager", "EntityManager", "LevelTicks", "ServerLevelTick", "TickingTracker"})
            opt("vanilla_tick_lists." + part + "ParkMixin", "TickSchedulerMixin", "TickSchedulerMixin", "net.minecraft.world.ticks.LevelTicks");
        opt("network_flush.ConnectionFlushBatchMixin", "NetReactorConnectionMixin", "NetReactor", "net.minecraft.network.Connection");
        opt("network_flush.TickChunksBatchMixin", "NetReactorConnectionMixin", "NetReactor", "net.minecraft.network.Connection");
        opt("worldgen_aquifer.AquiferCandidateMixin", "WorldgenSkipAquiferMixin", "WorldgenSkip",
                "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer");
        opt("worldgen_beardifier_bounds.BeardifierBoundsMixin", "WorldgenSkipBeardMixin", "WorldgenSkip",
                "net.minecraft.world.level.levelgen.Beardifier");
        opt("vanilla.AnimateTickBiomeMixin", "AmbientParticleSkipMixin", "AmbientParticleSkipMixin",
                "net.minecraft.client.multiplayer.ClientLevel");

        geo("geckolib.AnimationControllerQueueMixin", "GeoFastControllerMixin", "software.bernie.geckolib.core.animation.AnimationController", null);
        geo("geckolib.GeoRendererQuadMixin", "GeoFastQuadMixin", "software.bernie.geckolib.renderer.GeoRenderer", "embeddium");

        // the Rust noise kernels stand in for ImprovedNoise.noise: with theirs in it the game would not start (NativeMixinPlugin)
        OURS.put("noise.ImprovedNoiseGradientMixin", new Ours(NATIVE + "BlendedNoiseBatchMixin",
                "net.minecraft.world.level.levelgen.synth.BlendedNoise", () -> {
                    GameDefaults.ensure();
                    return Boolean.getBoolean("lab.native.noise") && dev.lull.nat.NativeLoader.hardwareProblem() == null;
                }));
    }

    /**
     * Theirs applies together with ours: our @Overwrite of that method declares MixinTouch.WRAPPABLE, so their injector
     * goes into it (their entity-section x overflow fix; their corner share for one-column noise chunks).
     */
    private static final Set<String> COEXIST = Set.of("vanilla_c2.EntitySectionXOverflowMixin", "vanilla_corner_table.NoiseChunkCornerShareMixin");

    private static void compat(String theirs, String ours, String target, String section, String option) {
        OURS.put(theirs, new Ours(COMPAT + ours, target, () -> Boolean.getBoolean("lab.merged.compat")
                && !installed("collections_of_optimizations") && compatOption(section, option)));
    }

    private static void opt(String theirs, String ours, String flag, String target) {
        OURS.put(theirs, new Ours("dev.lull.opt." + ours, target, () -> {
            GameDefaults.ensure();
            return Boolean.getBoolean("lab.opt.all") || Boolean.getBoolean("lab.opt." + flag);
        }));
    }

    private static void geo(String theirs, String ours, String target, String needs) {
        OURS.put(theirs, new Ours("dev.lull.geomixin." + ours, target, () -> {
            GameDefaults.ensure();
            return Boolean.getBoolean("lab.merged.geofast") && installed("geckolib") && !installed("gbf")
                    && !installed("collections_of_optimizations") && (needs == null || installed(needs));
        }));
    }

    private static boolean installed(String modId) {
        LoadingModList mods = LoadingModList.get();
        return mods != null && mods.getModFileById(modId) != null;
    }

    public static boolean present() {
        return installed("bons_and_furious");
    }

    /** Our compat mixin (the name after dev.lull.merged.compat.mixin.) is left out because of the bundled mod. */
    public static boolean leftOut(String ours) {
        if (!present()) return false;
        List<String> any = THEIRS.get(ours);
        if (any != null) return !readable() || any.stream().anyMatch(BonsArbiter::theirsApplies);
        List<String> all = THEIRS_WHEN_ALL.get(ours);
        if (all != null) return !readable() || all.stream().allMatch(BonsArbiter::theirsApplies);
        // a replacement of ours that is switched off must not go into their @Overwrite
        for (Ours o : OURS.values())
            if (o.mixin().equals(COMPAT + ours)) return !readable() || !o.gate().getAsBoolean();
        return false;
    }

    /** True when their switch {@code key} applies, or when that cannot be told (the safe side: theirs runs). */
    public static boolean theirsApplies(String key) {
        if (!present()) return false;
        if (!readable()) return true;
        Boolean known = STATES.get(key);   // (not computeIfAbsent: their decide asks cancellers, which may ask here again)
        if (known != null) return known;
        boolean applies = true;
        try {
            Object decision = Guards.DECIDE.invoke(null, key);
            Method state = decision.getClass().getDeclaredMethod("state");
            state.setAccessible(true);
            applies = "APPLY".equals(((Enum<?>) state.invoke(decision)).name());
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.out.println("[sleep/opt] Bons and Furious: switch " + key + " not read (" + e + "): ours stays out, theirs runs");
        }
        STATES.put(key, applies);
        return applies;
    }

    /** MixinCanceller's question: our replacement of this mixin of theirs really applies. */
    public static boolean cancels(String theirMixin) {
        if (!theirMixin.startsWith(THEIRS_PREFIX) || !present()) return false;   // (their Guards asks cancellers about other mods' mixins)
        Ours o = OURS.get(theirMixin.substring(THEIRS_PREFIX.length()));
        if (o == null || !readable() || !o.gate().getAsBoolean()) return false;
        boolean applies = o.mixin().startsWith(NATIVE)   // (its gate is the whole answer: with it on, the hook installs or the game stops)
                || (o.mixin().startsWith(COMPAT)
                ? dev.lull.merged.compat.core.CompatPlugin.willApply(o.mixin())
                : o.mixin().startsWith("dev.lull.opt.")
                        ? new dev.lull.opt.OptMixinPlugin().shouldApplyMixin(o.target(), o.mixin())
                        : new dev.lull.geomixin.GeoMixinPlugin().shouldApplyMixin(o.target(), o.mixin()));
        if (applies && CANCELLED.add(theirMixin))
            System.out.println("[sleep/opt] Bons and Furious: " + theirMixin.substring(THEIRS_PREFIX.length()) + " left out, "
                    + o.mixin().substring(o.mixin().lastIndexOf('.') + 1) + " runs there");
        return applies;
    }

    /** The engine's yield check: a mixin of theirs that will not run, or runs together with ours, is no conflict. */
    static boolean noConflict(String theirMixin) {
        if (!theirMixin.startsWith(THEIRS_PREFIX) || !present() || !readable()) return false;
        String name = theirMixin.substring(THEIRS_PREFIX.length());
        if (COEXIST.contains(name)) return true;
        Ours o = OURS.get(name);
        if (o != null && o.gate().getAsBoolean()) return true;
        String key = keyOf(theirMixin);
        return key != null && !theirsApplies(key);
    }

    private static final Map<String, Boolean> STATES = new ConcurrentHashMap<>();
    private static final Set<String> CANCELLED = ConcurrentHashMap.newKeySet();

    private static String keyOf(String theirMixin) {
        try {
            return (String) Guards.KEY_OF.invoke(null, theirMixin);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean readable() {
        return Guards.DECIDE != null;
    }

    /**
     * Their classes, reached by name: the mod is another jar and Mixin's plugins of both run on the game class loader.
     * Initialised on the first question, from shouldApplyMixin or later - after every config plugin's onLoad.
     */
    private static final class Guards {
        static final Method DECIDE, KEY_OF;

        static {
            Method decide = null, keyOf = null;
            try {
                ClassLoader loader = BonsArbiter.class.getClassLoader();
                Class.forName("bons.pure.config.PureConfig", true, loader).getMethod("load").invoke(null);
                Class<?> guards = Class.forName("bons.furious.guard.Guards", true, loader);
                guards.getMethod("load").invoke(null);
                decide = guards.getMethod("decide", String.class);
                decide.setAccessible(true);
                keyOf = guards.getDeclaredMethod("keyOf", String.class);
                keyOf.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                decide = null;
                System.out.println("[sleep/opt] Bons and Furious: its switches cannot be read (" + e
                        + "): Sleepium's overlapping patches stay out, its own run");
            }
            DECIDE = decide;
            KEY_OF = keyOf;
        }
    }

    /** config/sleepium-compat.toml before Forge loads it (mixin time): master switch and option, both on when absent. */
    private static boolean compatOption(String section, String option) {
        Path file = FMLPaths.CONFIGDIR.get().resolve("sleepium-compat.toml");
        if (!Files.exists(file)) return true;
        try (Reader in = Files.newBufferedReader(file)) {
            Config config = new TomlParser().parse(in);
            return !Boolean.FALSE.equals(config.get(new ArrayList<>(List.of("general", "enabled"))))
                    && !Boolean.FALSE.equals(config.get(new ArrayList<>(List.of(section, option))));
        } catch (java.io.IOException | RuntimeException e) {
            return true;
        }
    }

    /** AnimateTickBiome.biome(level, pos) while their switch applies, else null: our ambient-particle redirect's fallback. */
    public static java.lang.invoke.MethodHandle animateTickBiome(Class<?> level, Class<?> pos, Class<?> holder) {
        if (!present() || !theirsApplies("vanilla_animate_tick_uniform_biome")) return null;
        try {
            return java.lang.invoke.MethodHandles.publicLookup().findStatic(
                    Class.forName("bons.furious.patch.vanilla.AnimateTickBiome", true, BonsArbiter.class.getClassLoader()),
                    "biome", java.lang.invoke.MethodType.methodType(holder, level, pos));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }
}
