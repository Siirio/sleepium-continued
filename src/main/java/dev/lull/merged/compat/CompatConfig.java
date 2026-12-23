package dev.lull.merged.compat;

import dev.lull.merged.compat.core.FwaFastQuads;
import dev.lull.merged.compat.core.FwaLod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import net.minecraftforge.fml.event.config.ModConfigEvent.Loading;
import net.minecraftforge.fml.event.config.ModConfigEvent.Reloading;

/** The switches of the per-mod speed-ups: config/sleepium-compat.toml. From Collections of Optimizations (LGPL-3.0). */
public final class CompatConfig {
   public static final ForgeConfigSpec SPEC;
   private static final List<Runnable> BAKERS = new ArrayList<>();
public static boolean masterEnabled = true;
   public static boolean releaseStoppedServer = true;
   public static boolean curiosSkipSlotlessEntities = true;
   public static boolean curiosSkipClientTickOnNonPlayers = true;
   public static boolean curiosSkipNonPlayerRenderLayer = true;
   public static boolean curiosCacheEntitySlotLookup = true;
   public static boolean curiosFastEquippedItemMiss = true;
   public static boolean curiosFastFindFirstMiss = true;
   public static boolean curiosLastingMobPresence = true;
   public static boolean curiosReuseCurioMapView = true;
   public static boolean curiosReconcileCachedSlotModifiers = true;
   public static boolean curiosThreadSafeCaches = true;
   public static boolean curiosSkipForeignCapabilityLookup = true;
   public static boolean bettercombatCacheWeaponAttributes = true;
   public static boolean bettercombatOffhandOnlyTwoHandedCheck = true;
   public static boolean citadelFastModelRender = true;
   public static boolean citadelSkipNonLavaFluidRenderEvent = true;
   public static boolean xaerolibCacheConfigProfile = true;
   public static boolean xaerolibCacheEnforcementCheck = true;
   public static boolean xaerolibPersistBlockColors = true;
   public static int xaeroworldmapVramPollInterval = 500;
   public static int xaeroworldmapRenderProcessInterval = 4;
   public static boolean xaeroworldmapMarkLayersOnce = true;
   public static boolean xaeroworldmapMarkOnlyChangedChunk = true;
   public static int xaeroworldmapTileRefreshMillis = 1500;
   public static int xaeroworldmapSkippedChunksPerMilli = 16;
   public static boolean xaeroworldmapWriteWithinRenderDistance = true;
   public static boolean geckolibCacheBoneLookup = true;
   public static boolean emfDropZeroAngerEntries = true;
   public static boolean emfCacheNbtPerTick = true;
   public static boolean emfParseTokensWithoutExceptions = true;
   public static boolean emfCompiledPatterns = true;
   public static boolean emfIndexedResourceExists = true;
   public static boolean emfReuseCompiledAnimations = true;
   public static boolean etfStacklessPropertyExceptions = true;
   public static boolean etfWarmTextures = true;
   public static boolean etfTextureMemo = true;
   public static boolean geckolibPrimitiveEasing = true;
   public static boolean geckolibKeyframeLocals = true;
   public static boolean geckolibParseMolangNumbersWithoutExceptions = true;
   public static boolean geckolibShareAnimationData = true;
   public static boolean punchyCacheBlacklistMatch = true;
   public static boolean oculusSkipNameTagsInShadowPass = true;
   public static int xaeroMinimapRenderFpsCap = 0;
   public static boolean xaeroMinimapDeferRadarUpdate = true;
   public static boolean xaeroMinimapSkipHiddenRadar = true;
   public static boolean terrablenderCacheNamespaceRule = true;
   public static boolean terrablenderThreadLocalAreaCache = true;
   public static boolean terrablenderDedupeStackedLayers = true;
   public static boolean biomeswevegoneSkipForeignChunkTerrain = true;
   public static boolean cncSkipClientEncounterScans = true;
   public static int cncEncounterScanInterval = 5;
   public static boolean cncSkipForeignEntityAnimations = true;
   public static boolean cncSkipRedundantDimensionRefresh = true;
   public static boolean cncGateCaribouDashScan = true;
   public static boolean cncCacheWechugeFogScan = true;
   public static int cncSasquatchTextureScanInterval = 4;
   public static boolean cncSkipClientWoodKnockScan = true;
   public static boolean cncFixSobbingShaderStomp = true;
   public static boolean dynamictreesLeanLeafPlacement = true;
   public static boolean dynamictreesLeanLeafHydration = true;
   public static boolean dynamictreesCacheThickTrunkShape = true;
   public static boolean dynamictreesBoundedRapidRot = true;
   public static boolean skarriermobsSkipForeignEntityAnimations = true;
   public static boolean skarriermobsLeanDaylightBurnScan = true;
   public static boolean skarriermobsLeanResisteelToolScan = true;
   public static boolean skarriermobsLeanResisteelSwordScan = true;
   public static boolean skarriermobsLeanResisteelSetTracking = true;
   public static boolean skarriermobsLeanTargetProximityScans = true;
   public static boolean skarriermobsNarrowRegionScans = true;
   public static boolean lithostitchedFastTemplateShuffle = true;
   public static boolean lithostitchedCacheBiomeModifierList = true;
   public static boolean lithostitchedCacheBlockSwapMap = true;
   public static boolean radiumNoThrowMethodOverrideScan = true;
   public static boolean modernfixOrderedModelLocations = true;
   public static boolean terrablenderLazyNamespaceRules = true;
   public static boolean forgeArmorTexturePathCache = true;
   public static boolean punchyCacheResourceStackMisses = true;
   public static boolean punchySkipEmfDebugTrace = true;
   public static boolean punchyMemoBlacklistMatch = true;
   public static boolean punchyCacheItemIds = true;
   public static boolean punchySkipUnusedGeoScan = true;
   public static boolean punchyMemoActiveMixOptions = true;
   public static boolean punchyMemoAnimationMerge = true;
   public static boolean punchyMemoSpearChecks = true;
   public static boolean punchyMemoMissingClientClass = true;
   public static boolean alltheleaksSkipCrashReportGc = true;
   public static boolean alltheleaksSkipServerStopGc = true;
   public static boolean placeboSkipEmptyEnchantmentEvent = true;
   public static boolean elysiumapiMemoClimateSample = true;
   public static boolean elysiumapiResolveBiomeOnce = true;
   public static boolean elysiumapiCacheSoundTransformers = true;
   public static boolean balmMemoDynamicModelKeys = true;
   public static boolean balmCacheConfigIdentifier = true;
   public static boolean sophisticatedbackpacksLazyShapes = true;
   public static boolean moonlightSkipEmptyMapMarkerScan = true;
   public static boolean wrFastPossessionChecks = true;
   public static boolean wrSkipIdleWitherScans = true;
   public static boolean wrFixAnimationLeak = true;
   public static boolean immersiveweatheringFastSpread = true;
   public static boolean immersiveweatheringGrowthTable = true;
   public static boolean immersiveweatheringOneChanceRoll = true;
   public static boolean immersiveweatheringAreaScan = true;
   public static boolean immersiveweatheringLeanFluidGenerators = true;
   public static boolean immersiveweatheringLeafPileTint = true;
   public static boolean cataclysmCacheShakeScan = true;
   public static boolean cataclysmSkipIdleAnimate = true;
   public static boolean cataclysmReuseLayerPose = true;
   public static boolean cataclysmLeanPoseReset = true;
   public static boolean cataclysmCacheCicleTexture = true;
   public static boolean cataclysmCacheTentacleLight = true;
   public static boolean cataclysmPruneLightningRenders = true;
   public static boolean cataclysmScanOnlyOnDamageTicks = true;
   public static boolean cataclysmSkipClientBeamEntityScan = true;
   public static boolean cataclysmSkipEmpScanWithoutEmp = true;
   public static boolean cataclysmTentacleDistanceBeforeSight = true;
   public static boolean cataclysmUnsyncedMissileFuse = true;
   public static boolean cataclysmSandstormSoundCleanup = true;
   public static boolean cataclysmCacheCapabilities = true;
   public static boolean cataclysmShareItemRenderer = true;
   public static boolean cataclysmBossMusicOnChange = true;
   public static boolean cataclysmFastStructureCheck = true;
   public static boolean cataclysmBasaltPrecheck = true;
   public static boolean cataclysmSkipIdleArmPoseEvent = true;
   public static boolean cataclysmQuietTentacleLoad = true;
   public static boolean cataclysmLazyMonstrousHelmScan = true;
   public static boolean cataclysmLeanDeeplingSwimRefresh = true;
   public static boolean cataclysmDeeplingRideCheckFirst = true;
   public static boolean cataclysmSwimCheckFirst = true;
   public static boolean cataclysmLeanRiftBlockBreaking = true;
   public static boolean cataclysmSkipServerLegSolver = true;
   public static boolean cataclysmCacheHomeDimension = true;
   public static boolean legendarymonstersCacheShakeScan = true;
   public static int legendarymonstersBossMusicInterval = 10;
   public static boolean legendarymonstersSkipDeadZoomWork = true;
   public static boolean legendarymonstersGuardCameraNullPlayer = true;
   public static boolean legendarymonstersFixAnnihilatorProcChance = true;
   public static boolean ambientsoundsMemoBiomeMatch = true;
   public static boolean cosmeticarmorPerPlayerRestoreQueue = true;
   public static boolean alexsmobsSkipCreeperAvoidGoals = true;
   public static int alexsmobsSpiderFlyScanInterval = 10;
   public static boolean alexsmobsReleaseLevelMaps = true;
   public static boolean alexsmobsCrowScanPrecheck = true;
   public static boolean alexscavesMemoRareBiomeQuads = true;
   public static boolean alexscavesMemoClimateSample = true;
   public static boolean alexscavesCacheShakeScan = true;
   public static boolean alexscavesBiomeSampleTickCache = true;
   public static boolean alexscavesSingleMagnetQuery = true;
   public static boolean alexscavesRadiumEntityCollisions = true;
   public static boolean alexscavesSkipDisabledBiomeHook = true;
   public static boolean alexscavesSkipUnlistedDimensionHook = true;
   public static boolean alexscavesSkipDeadCaveMaps = true;
   public static boolean alexscavesCabinLootWithDimensions = true;
   public static boolean architecturyDirectEventDispatch = true;
   public static boolean flywheelParkWorkers = true;
   public static boolean flywheelWarmPrograms = true;
   public static boolean xaeroworldmapLazyTileHeights = true;
   public static boolean xaeroworldmapSkipUploadBenchmark = true;
   public static boolean vanillaSpreadEntityTicks = true;
   public static boolean vanillaSpreadMoreEntityTicks = true;
   public static boolean alltheleaksPruneDeadReferences = true;
   public static boolean alltheleaksLazyLeakSummary = true;
   public static int xaeroworldmapUploadHeadroomMicros = 1000;
   public static boolean xaeroworldmapOpenReflectedFields = true;
   public static boolean xaeroworldmapOrphanUploadPbo = true;
   public static boolean xaeroworldmapIdleMapFrameWait = true;
   public static int xaeroworldmapMapFrameSpinTail = 200;
   public static boolean distanthorizonsClearBiomeCachesOnUnload = true;
   public static boolean distanthorizonsMemoBiomeBlendColors = true;
   public static boolean distanthorizonsCacheChunkBiomeLookup = true;
   public static boolean celestisynthFastCapabilityLookup = true;
   public static boolean hexereiLazyModelSwaps = false;
   public static boolean companionsLeanEntityTracker = true;
   public static boolean companionsDeferTeslaRebuild = true;
   public static int companionsTeslaPruneInterval = 200;
   public static boolean companionsFastOwnerWalk = true;
   public static boolean starcatcherTournamentProfileFallback = true;
   public static boolean neobackportsCacheComponentDefaults = true;
   public static boolean blessfulledFixGeckolibHurtOverlay = true;
   public static boolean blessfulledSkipInvisibleHurtOverlay = true;
   public static boolean blessfulledSkipIdleSwingSound = true;
   public static boolean blessfulledBatchPopupFlush = true;
   public static boolean sophisticatedbackpacksSkipEntityDataChecks = true;
   public static boolean netherexpCacheAntidoteEffect = true;
   public static boolean netherexpLeanSanctumCompassTick = true;
   public static boolean netherexpLeanSanctumCompassTooltip = true;
   public static boolean netherexpLeanCandlePlayerScan = true;
   public static boolean netherexpThrottleCandleEffectRefresh = true;
   public static boolean lionfishapiLeanFluidCollision = true;
   public static boolean lionfishapiSkipIdleFluidRenderEvent = true;
   public static boolean lionfishapiCacheModelDescendants = true;
   public static boolean lionfishapiFastModelRender = true;
   public static boolean lionfishapiReuseBoxRotations = true;
   public static boolean lionfishapiCacheModelParts = true;
   public static boolean lionfishapiLeanModelAnimator = true;
   public static boolean lionfishapiLeanKeyframeAnimation = true;
   public static boolean chimesSkipClientPhantomScan = true;
   public static boolean renderfixCullBoundaryFaces = true;
   public static boolean renderfixCutoutBinaryAlpha = true;
   public static int chimesPhantomScanInterval = 4;
   public static boolean audioytSkipEmptyJukeboxSections = true;
   public static boolean trialsSkipEmptyCrafterLookup = true;
   public static boolean farmandcharmSkipEmptySiloLookup = true;
   public static int libraryferretBeaconInterval = 4;
   public static int tomsstorageTerminalRefreshInterval = 4;
   public static int primalDreamcatcherScanInterval = 4;
   public static boolean nostructureoverlapIndexPlaced = true;
   public static boolean primalSkipUnchangedConchPet = true;
   public static int legendarymonstersSomberTrapdoorMessageInterval = 4;
   public static int blockfactorybossesSpawnerInterval = 4;

   private CompatConfig() {
   }

   private static BooleanValue gate(BooleanValue value, CompatConfig.BoolSink sink) {
      BAKERS.add(() -> sink.accept(masterEnabled && (Boolean)value.get()));
      return value;
   }

   private static void gate(IntValue value, int disabled, IntConsumer sink) {
      BAKERS.add(() -> sink.accept(masterEnabled ? (Integer)value.get() : disabled));
   }

   private static void gate(DoubleValue value, double disabled, DoubleConsumer sink) {
      BAKERS.add(() -> sink.accept(masterEnabled ? (Double)value.get() : disabled));
   }

   private static void plain(IntValue value, IntConsumer sink) {
      BAKERS.add(() -> sink.accept((Integer)value.get()));
   }

   private static void plain(DoubleValue value, DoubleConsumer sink) {
      BAKERS.add(() -> sink.accept((Double)value.get()));
   }

   private static void define(Builder builder) {
      builder.comment("Master switch for every patch in this mod. Useful for A/B testing.").push("general");
      BooleanValue master = builder.define("enabled", true);
      BAKERS.add(() -> masterEnabled = (Boolean)master.get());
      builder.pop();
      builder.comment("Curios API patches.").push("curios");
      gate(
         builder.comment("Skip the per-tick curios handler for entity types that have no curio slots at all.").define("skipSlotlessEntities", true),
         v -> curiosSkipSlotlessEntities = v
      );
      gate(
         builder.comment("Skip the client-side curios tick for non-player entities.").define("skipClientTickOnNonPlayers", true),
         v -> curiosSkipClientTickOnNonPlayers = v
      );
      gate(
         builder.comment("Never attach the Curios render layer to non-player entity renderers.").define("skipNonPlayerRenderLayer", true),
         v -> curiosSkipNonPlayerRenderLayer = v
      );
      gate(
         builder.comment("Cache the per-entity curio slot lookup on the entity itself.").define("cacheEntitySlotLookup", true),
         v -> curiosCacheEntitySlotLookup = v
      );
      gate(
         builder.comment("Answer 'this entity is not wearing that item' from a per-tick set instead of a full curios inventory walk.")
            .define("fastEquippedItemMiss", true),
         v -> curiosFastEquippedItemMiss = v
      );
      gate(
         builder.comment("Answer ICuriosItemHandler#findFirstCurio(Item) from the same per-tick set instead of walking every slot handler.")
            .define("fastFindFirstMiss", true),
         v -> curiosFastFindFirstMiss = v
      );
      gate(
         builder.comment(
               "Keep a mob's set of worn curios until its curio inventory actually changes instead of rebuilding it every tick. Zombies, skeletons and other mobs that Artifacts gives curio slots to had the set rebuilt on every tick. Players still rebuild every tick."
            )
            .define("lastingMobPresence", true),
         v -> curiosLastingMobPresence = v
      );
      gate(
         builder.comment("Hand out one reusable unmodifiable view of an entity's curio slot map instead of wrapping the map again on every single call.")
            .define("reuseCurioMapView", true),
         v -> curiosReuseCurioMapView = v
      );
      gate(
         builder.comment(
               "Stop Curios from throwing away extra slots that a different slot type is providing, and stop the per tick scan that goes with it. Slot bonuses an item grants while worn are transient, so Curios writes them into the save as cached modifiers and restores them on load so the slot count is right before the items are ticked back on. On the first tick it is supposed to drop that cache again, keeping only the entries that a worn item still vouches for, but it only ever asks the items sitting in the same slot type as the bonus. A Relics belt grants charm slots from the belt slot and a cursed ring grants a blasphemy slot from the ring slot, so their cached entries are never vouched for and never dropped: every tick Curios rebuilds the attribute map of every charm and every blasphemy looking for them, and the moment a charm that itself grants charm slots is equipped the whole charm cache is purged, the belt's bonus with it, the charm slots shrink and the charms in them fall out (Curios issue 575, the reason the pack carried the Curios pre-calculate slots mod, which re-applied every modifier of every curio every tick instead). With this on a restored cache entry is dropped the moment anyone re-applies that modifier, the first purge waits one tick so the equip pass and equip hooks have run, and what is still cached after that is checked against every worn curio and armour piece before it goes. Steady state is a handful of isEmpty checks per player per tick. Server."
            )
            .define("reconcileCachedSlotModifiers", true),
         v -> curiosReconcileCachedSlotModifiers = v
      );
      gate(
         builder.comment(
               "Make the two caches Curios keys by slot name safe to touch from two threads. The slot UUID cache and the slot attribute cache are plain HashMaps filled through computeIfAbsent, and in single player the render thread fills them from tooltips and the render layer while the server thread fills them from the equip pass, which is the case where a HashMap can hand back a wrong entry or spin inside a resize. With this on both are swapped for concurrent maps when the class loads. This one is decided when the Curios classes first load, which is before configs finish loading, so turning it off only takes effect from the next game start."
            )
            .define("threadSafeCaches", true),
         v -> curiosThreadSafeCaches = v
      );
      gate(
         builder.comment(
               "Answer other mods' capability questions on living entities without looking up the entity's curio slots first. Every time any mod asks any living entity for any capability, Curios is asked too, and before it even checks whether the question is about its own inventory it looks up the slot layout for that entity type. For every capability that is not the Curios inventory the answer is always nothing, whether the entity has slots or not. With this on that same nothing comes back straight away, and questions about the Curios inventory go through the normal lookup. Turn it off for stock behaviour."
            )
            .define("skipForeignCapabilityLookup", true),
         v -> curiosSkipForeignCapabilityLookup = v
      );
      builder.pop();
      builder.comment("Flywheel patches (Create's renderer).").push("flywheel");
      gate(
         builder.comment(
               "Wake Flywheel's worker threads by parking and unparking them instead of a shared lock. With the lock, the render thread had to wait for a low priority worker that was holding it while chunk generation kept every core busy, which showed up as 50 to 90 ms hitches while flying. Takes effect on the next launch."
            )
            .define("parkWorkers", true),
         v -> flywheelParkWorkers = v
      );
      gate(
         builder.comment(
               "Remember which Flywheel shader programs the game had to build (chests, bells, Create machines and so on) and build them again right after start-up, one per tick, starting on the title screen. Flywheel only builds a program the first time something needs it, and each one froze the game for about 20 ms, so walking into a village or a structure stuttered once per new kind of block. The list is kept in config/collections_of_optimizations/warm-flywheel.txt. Client."
            )
            .define("warmPrograms", true),
         v -> flywheelWarmPrograms = v
      );
      builder.pop();
      builder.comment("Better Combat patches.").push("bettercombat");
      gate(
         builder.comment(
               "Cache WeaponRegistry#getAttributes per item. Stock does a registry reverse lookup plus a map get on every Player#getItemBySlot call, twice."
            )
            .define("cacheWeaponAttributes", true),
         v -> bettercombatCacheWeaponAttributes = v
      );
      gate(
         builder.comment(
               "Run Better Combat's two-handed offhand check only when the offhand slot is asked for. Stock runs two weapon lookups on every Player#getItemBySlot call for every slot, and the branch flip when a weapon is held keeps the JIT deoptimising it."
            )
            .define("offhandOnlyTwoHandedCheck", true),
         v -> bettercombatOffhandOnlyTwoHandedCheck = v
      );
      builder.pop();
      builder.comment("Citadel patches.").push("citadel");
      gate(
         builder.comment(
               "Draw Citadel model boxes (Alex's Mobs, Alex's Caves and every other Citadel model) through Embeddium's bulk vertex writer, the same path Embeddium gives vanilla models. Stock allocates a vector per quad and per vertex and pushes every vertex through the per-vertex BufferBuilder path, which is several times slower and much slower again with a shader pack."
            )
            .define("fastModelRender", true),
         v -> citadelFastModelRender = v
      );
      gate(
         builder.comment(
               "Stop Citadel firing an event for every water block the chunk builder meshes. Citadel builds a new event object and sends it through the whole Forge event bus every time the game asks which render layer a fluid block goes in, so a mod could swap it. In this pack only Alex's Mobs listens, and it only ever changes lava while you have Lava Vision. With this on the event still fires for lava exactly as before, but is skipped for every other fluid while Alex's Mobs is the only listener. If any other mod starts listening it fires for everything again. Client side only. Turn it off for stock behaviour."
            )
            .define("skipNonLavaFluidRenderEvent", true),
         v -> citadelSkipNonLavaFluidRenderEvent = v
      );
      builder.pop();
      builder.comment("XaeroLib patches.").push("xaerolib");
      gate(
         builder.comment("Resolve the active config profile once per client tick instead of on every single config read.").define("cacheConfigProfile", true),
         v -> xaerolibCacheConfigProfile = v
      );
      gate(
         builder.comment("Answer the server-enforcement check once per client tick. Stock runs a second full config read inside every config read.")
            .define("cacheEnforcementCheck", true),
         v -> xaerolibCacheEnforcementCheck = v
      );
      gate(
         builder.comment(
               "Keep the map colour Xaero's minimap and world map work out for each block texture in a small file and reuse it next time. Without it, the first time each kind of block shows up in a session the map reads that block's texture out of its mod file on the render thread, a few milliseconds each, which is a stutter when you walk into a new structure. The file starts over by itself when mods or resource packs change."
            )
            .define("persistBlockColors", true),
         v -> xaerolibPersistBlockColors = v
      );
      builder.pop();
      builder.comment("Xaero's World Map patches.").push("xaeroworldmap");
      gate(
         builder.comment(
               "Give new map tiles a shared empty height table and make each tile its own copy only when a height is first written. The map writer makes tiles for every chunk around you before it knows the chunk can be drawn, and each one used to allocate two 8 KB height tables straight away, which at high render distance was over 100 MB per second of garbage on the render thread. Tiles that get drawn behave exactly as before. Takes effect on the next launch."
            )
            .define("lazyTileHeights", true),
         v -> xaeroworldmapLazyTileHeights = v
      );
      gate(
         builder.comment(
               "Skip the world map's texture upload benchmark. For the first few hundred map texture uploads of every launch, of each of seven kinds, Xaero's World Map waits for the graphics card to finish all queued work twice per upload just to time it, and the timings are only ever shown in a debug line. Each wait stalls the frame for as long as the card takes to drain, which is what made the map stutter while you explore early in a session. Uploads themselves are unchanged. Client."
            )
            .define("skipUploadBenchmark", true),
         v -> xaeroworldmapSkipUploadBenchmark = v
      );
      gate(
         builder.comment(
               "Milliseconds between the map limiter's free VRAM query, which stock fires a blocking glGetIntegerv for on every single frame. 0 restores the stock every frame behaviour. Client."
            )
            .defineInRange("vramPollInterval", 500, 0, 60000),
         0,
         v -> xaeroworldmapVramPollInterval = v
      );
      gate(
         builder.comment(
               "Run the map tile upload pass at most this often in milliseconds instead of once per rendered frame, so its per frame time budget stops scaling with framerate. The world map screen is never throttled. 0 disables."
            )
            .defineInRange("renderProcessInterval", 4, 0, 200),
         0,
         v -> xaeroworldmapRenderProcessInterval = v
      );
      gate(
         builder.comment(
               "Mark a map region's other cave layers as outdated once per frame instead of once for every chunk written into it. In singleplayer every region is world save data, so stock looks up and flags the same region in every loaded cave layer for each chunk the map writer visits, which is about half of the writer's render thread time and grows with every cave depth you have mapped. The flags only ever get set, so the map is identical. Client."
            )
            .define("markLayersOnce", true),
         v -> xaeroworldmapMarkLayersOnce = v
      );
      gate(
         builder.comment(
               "A block change, a light update or a chunk loading or unloading made the map redraw that chunk and all eight around it on the render thread. The map does not read across chunk borders, so only the chunk that changed is redrawn. Looks the same. Client."
            )
            .define("markOnlyChangedChunk", true),
         v -> xaeroworldmapMarkOnlyChangedChunk = v
      );
      gate(
         builder.comment(
               "Every chunk that loads made the map work out the colour of all 4096 pixels of its 4x4 chunk square again on the render thread. A square that keeps changing is redrawn at most this often in milliseconds, so freshly explored land can take that long to show up on the map. 0 disables. Client."
            )
            .defineInRange("tileRefreshMillis", 1500, 0, 10000),
         0,
         v -> xaeroworldmapTileRefreshMillis = v
      );
      gate(
         builder.comment(
               "How many already mapped chunks the map writer may walk past per millisecond. Stock keeps walking through every loaded chunk until it finds one to update or has used 8.7 % of the frame, so with a large loaded area it always takes that 8.7 %, even standing still. 16 still visits 4000 loaded chunks four times a second. The world map screen is never limited. 0 restores the stock behaviour. Client."
            )
            .defineInRange("skippedChunksPerMilli", 16, 0, 10000),
         0,
         v -> xaeroworldmapSkippedChunksPerMilli = v
      );
      gate(
         builder.comment(
               "Only write chunks inside your render distance into the world map. In singleplayer Xaero ignores its own writing distance and maps everything the game keeps loaded, so with CheapRD far terrain the writer walks four times the area and takes its full frame share all the time. Far chunks still get mapped once you get closer. The world map screen is never limited. Client."
            )
            .define("writeWithinRenderDistance", true),
         v -> xaeroworldmapWriteWithinRenderDistance = v
      );
      gate(
         builder.comment(
               "Wait out the world map screen's frame budget by parking instead of spinning. While the map screen is open Xaero busy loops on System.nanoTime until 1.6ms of the frame has passed, which burns a whole core for most of every map frame. Pacing is unchanged, the thread just idles instead."
            )
            .define("idleMapFrameWait", true),
         v -> xaeroworldmapIdleMapFrameWait = v
      );
      gate(
         builder.comment(
               "Microseconds of the world map frame budget still spent spinning, so the wait ends on time even though the operating system wakes a parked thread late. Raise it if the map screen feels choppier than before, lower it to give the core back sooner."
            )
            .defineInRange("mapFrameSpinTail", 200, 0, 1600),
         1600,
         v -> xaeroworldmapMapFrameSpinTail = v
      );
      gate(
         builder.comment(
               "Microseconds of upload headroom the map assumes a saturated frame still has. Stock hardcodes 3000 and spends a quarter of it uploading region textures every frame, so at 200fps the map takes 750us of a 5ms frame. The floor only applies once the frame has no time left, so lowering it changes nothing at 60fps. The world map screen always uses the stock value. 3000 restores stock."
            )
            .defineInRange("uploadHeadroomMicros", 1000, 100, 3000),
         3000,
         v -> xaeroworldmapUploadHeadroomMicros = v
      );
      gate(
         builder.comment(
               "Discard the old contents of a region texture's pixel buffer before mapping it for writing. Stock maps a buffer the driver may still be reading last frame's texture upload out of, which blocks the render thread until the GPU catches up."
            )
            .define("orphanUploadPbo", true),
         v -> xaeroworldmapOrphanUploadPbo = v
      );
      gate(
         builder.comment(
               "Open Xaero's World Map reflected fields once instead of paying the access check on every read. Stock reads the per-chunk clean flag through an unopened Field for every chunk it writes, and toggles setAccessible on and off around every scheduled task queue read."
            )
            .define("openReflectedFields", true),
         v -> xaeroworldmapOpenReflectedFields = v
      );
      builder.pop();
      builder.comment("GeckoLib patches.").push("geckolib");
      gate(builder.comment("Memoise BakedGeoModel#getBone(String) per baked model.").define("cacheBoneLookup", true), v -> geckolibCacheBoneLookup = v);
      gate(
         builder.comment(
               "Evaluate GeckoLib's own easing curves on primitive doubles instead of boxing a Double into and out of every curve call. Every animated bone runs this on every frame. Easing functions from other mods keep the boxed call."
            )
            .define("primitiveEasing", true),
         v -> geckolibPrimitiveEasing = v
      );
      gate(
         builder.comment(
               "Find the current keyframe of every animated bone without building a throwaway location object for it. GeckoLib looks up the keyframe under the play head about nine times per animated bone per controller per frame, and every lookup wraps its answer in a small object that is unpacked on the next line and thrown away. With this on the same keyframe and the same start tick are worked out with the exact same arithmetic, in the same order, straight into locals, so every pose is bit for bit what it was. Turn it off for stock behaviour."
            )
            .define("keyframeLocals", true),
         v -> geckolibKeyframeLocals = v
      );
      gate(
         builder.comment(
               "Stop reading animation files throwing a stack trace for every formula. GeckoLib reads each keyframe value in an animation file by first trying to turn the text into a number and, when that fails because the value is a Molang formula such as math.sin(query.anim_time), catching the NumberFormatException and parsing it as a formula instead. A model pack reads thousands of formulas at launch and every failed number parse copies the loading thread's call stack. With this on the text is only handed to the number parser when its first character, after any spaces and sign, could start a number at all, a digit, a dot, or the N and I of NaN and Infinity, and everything else gets one shared exception with no stack that the same catch block handles in the same way. Anything the real number parser accepts still goes through it unchanged. Client."
            )
            .define("parseMolangNumbersWithoutExceptions", true),
         v -> geckolibParseMolangNumbersWithoutExceptions = v
      );
      gate(
         builder.comment(
               "Keep one copy of equal keyframe data instead of one per keyframe. GeckoLib reads every keyframe of every animation file into its own objects: a number object per axis, a keyframe object per axis and an empty easing list per keyframe. A big pack ends up with over two million of each, most of them equal (zero, the same angle, the same step), and all of it stays in memory for the whole session, which makes the collector start its cleanup cycles sooner. With this on equal numbers and equal keyframes without easing arguments are created once and shared while animation files load. They are never changed after loading, so every pose is what it was. The lookup tables are dropped a few seconds after loading ends. Client."
            )
            .define("shareAnimationData", true),
         v -> geckolibShareAnimationData = v
      );
      builder.pop();
      builder.comment("ModernFix patches.").push("modernfix");
      gate(
         builder.comment(
               "Let mods walk ModernFix's list of model locations in a straight line. With ModernFix's dynamic resources on, every model bake handler is shown a set of every model location in the game, millions of entries, and mods such as Mekanism, Alex's Mobs and Alex's Caves walk all of it on every resource load. That set keeps its order as a chain of links scattered over a huge table, so each step is a cache miss. With this on the same set also records its entries in the order they went in and walks that list instead, giving the same entries in the same order. Lookups and sizes still come from the set itself, and if anything ever removes from the set it goes back to the stock walk. Client. Turn it off for stock behaviour."
            )
            .define("orderedModelLocations", true),
         v -> modernfixOrderedModelLocations = v
      );
      builder.pop();
      builder.comment("Entity Model Features patches.").push("emf");
      gate(
         builder.comment("Stop the anger time map growing one entry per neutral mob ever rendered.").define("dropZeroAngerEntries", true),
         v -> emfDropZeroAngerEntries = v
      );
      gate(
         builder.comment(
               "Remember each nbt() animation result per entity for one client tick instead of serialising the whole entity to NBT and regex matching it on every frame. Equipment or inventory changes show up at most one tick later. Client."
            )
            .define("cacheNbtPerTick", true),
         v -> emfCacheNbtPerTick = v
      );
      gate(
         builder.comment(
               "Stop the animation expression parser throwing a stack trace for every variable name it reads. Each piece of an animation expression in a model file, a bone angle formula, a condition, a variable, is first handed to the number parser, and anything that is not a number, which is nearly every name like head_rx or is_hurt, makes it throw a NumberFormatException that the parser catches to learn that the piece is a variable. A model pack with a few hundred animated models builds hundreds of thousands of those at launch, each one copying the loading thread's deep call stack. With this on a piece is only handed to the real number parser when its first character, after any spaces and sign, could start a number at all, which are a digit, a dot, or the N and I of NaN and Infinity, and everything else gets one shared exception with no stack that the same catch block handles in the same way. Every number the real parser accepts, including 1f, .5, hex floats, NaN and Infinity, still goes through it unchanged. Client."
            )
            .define("parseTokensWithoutExceptions", true),
         v -> emfParseTokensWithoutExceptions = v
      );
      gate(
         builder.comment(
               "Compile the handful of regular expressions EMF checks every animation variable against once instead of on every check, and walk animation text with a plain character loop instead of a stream, while models load."
            )
            .define("compiledPatterns", true),
         v -> emfCompiledPatterns = v
      );
      gate(
         builder.comment(
               "Answer the misses of the model file existence check from the list EMF already made. EMF lists every model file under emf/cem and optifine/cem once per resource reload, but for every file that is not in that list it still asked each resource pack in turn, hundreds of packs on disk, whether the file exists, and nearly every such question is a miss. With this on those misses are answered from the list, and files are found exactly as before. Client."
            )
            .define("indexedResourceExists", true),
         v -> emfIndexedResourceExists = v
      );
      gate(
         builder.comment(
               "Keep each compiled animation class EMF makes and hand the same class back whenever a model with the same animations is built again. EMF turns the animation formulas of every animated model into a small class with its own class loader each time that model is built, and models are built again at runtime, for example statues and other blocks or mobs that make a fresh model. Every rebuilt model left a dead class behind, and each time the garbage collector found a dead class it had to sweep the whole compiled code cache during its remark pause, which turned a 35 ms pause into a 70 ms freeze every minute or so. With this on the bytes of each new animation class are compared with the classes already made and an identical class is reused, so no animation class ever dies and the remark pause stays short. Animations run the same code as before. Client."
            )
            .define("reuseCompiledAnimations", true),
         v -> emfReuseCompiledAnimations = v
      );
      builder.pop();
      builder.comment("Oculus / Iris shadow pass patches.").push("oculus");
      gate(
         builder.comment("Skip entity name tags while rendering the shadow map.").define("skipNameTagsInShadowPass", true),
         v -> oculusSkipNameTagsInShadowPass = v
      );
      builder.pop();
      builder.comment("Xaero's Minimap patches.").push("xaerominimap");
      gate(
         builder.comment(
               "Maximum times per second the minimap redraws its map contents. Anything below the client frame rate leaves a visibly stale minimap, so this is off by default. 0 restores the stock every frame behaviour. Client."
            )
            .defineInRange("renderFpsCap", 0, 0, 260),
         0,
         v -> xaeroMinimapRenderFpsCap = v
      );
      gate(
         builder.comment(
               "Rebuild the radar entity lists right after the frame that holds the client tick instead of inside the tick. Sorting every loaded entity into its radar category is one of the larger parts of the client tick near villages and farms, and the tick frame is the slow one. The lists are rebuilt from the same tick, one frame later. Client."
            )
            .define("deferRadarUpdate", true),
         v -> xaeroMinimapDeferRadarUpdate = v
      );
      gate(
         builder.comment(
               "Skip the radar entity lists while the minimap is hidden and no screen is open. The radar sorts every loaded entity into its categories each tick, and with the minimap turned off nothing reads the result. The world map still gets them while it is open. Client."
            )
            .define("skipHiddenRadar", true),
         v -> xaeroMinimapSkipHiddenRadar = v
      );
      builder.pop();
      builder.comment("Oh The Biomes We've Gone patches.").push("biomeswevegone");
      gate(
         builder.comment(
               "Skip the Crag Gardens and Basalt Barrera terrain passes in chunks where neither biome can show up. Both passes run on every chunk generated in every dimension and build four noise generators, two weighted state providers and 512 biome lookups before they ever check whether the biome is present. The biome lookup they use blends in a little of the neighbouring chunks near the edges, so a pass is only skipped when neither the chunk itself nor any of the eight chunks around it has the biome, and it always runs when a neighbour cannot be checked, so cliffs and hexagons along a biome border come out exactly as before."
            )
            .define("skipForeignChunkTerrain", true),
         v -> biomeswevegoneSkipForeignChunkTerrain = v
      );
      builder.pop();
      builder.comment("TerraBlender patches.").push("terrablender");
      gate(
         builder.comment("Cache TerraBlender's per-block namespace lookup for the duration of a biome.").define("cacheNamespaceRule", true),
         v -> terrablenderCacheNamespaceRule = v
      );
      gate(
         builder.comment(
               "Give every chunk generation worker its own copy of TerraBlender's region noise cache in front of the shared one behind a lock. The lock is taken on every biome region lookup during world generation and sixteen workers fight over it. Values missing from a worker's copy still come from the shared cache, because working them out uses each layer's shared random state and must stay under the lock."
            )
            .define("threadLocalAreaCache", true),
         v -> terrablenderThreadLocalAreaCache = v
      );
      gate(
         builder.comment(
               "Build a TerraBlender namespace's surface rules only when a chunk first needs them. For every chunk's surface pass TerraBlender builds the full surface rule tree of every mod that registered surface rules, hundreds of objects each, although a chunk usually only ever reaches one or two of them. With this on, a namespace whose rules are made only of vanilla rule types is built the first time a block in that chunk actually asks for it, with the very same call. Vanilla's rule conditions work out their answer from the chunk's current position whenever they are first asked, so building them later gives the same blocks. A namespace containing any other mod's rule types is built up front as before, and if any other mod changes the vanilla rule classes this patch has not checked, everything is built up front and the log says why once. Turn it off for stock behaviour."
            )
            .define("lazyNamespaceRules", true),
         v -> terrablenderLazyNamespaceRules = v
      );
      gate(
         builder.comment(
               "Drop repeated layers of TerraBlender's overworld and nether surface rules. TerraBlender writes its wrapped surface rules into level.dat and wraps them again on the next load, so every time a world is opened one more full copy of every mod's surface rules is stacked under the last. Below the surface each copy is walked in turn and gives the same answer as the first, so a world opened fifteen times runs the rules fifteen times per block and level.dat keeps growing. With this on, a layer whose rules are identical to a layer above it is skipped; layers that differ, such as rules saved by an older version of a mod, are kept in order, so the generated blocks are the same. Turn it off for stock behaviour."
            )
            .define("dedupeStackedLayers", true),
         v -> terrablenderDedupeStackedLayers = v
      );
      builder.pop();
      builder.comment("Critters n' Crawlers patches.").push("cnc");
      gate(
         builder.comment(
               "Skip the twenty seven 'have you met this animal yet' player tick handlers on the client. Each one scans a four block box for its own mob and walks your whole inventory before it looks at the flag it is trying to set, and the client copy of that flag is overwritten by the server sync anyway."
            )
            .define("skipClientEncounterScans", true),
         v -> cncSkipClientEncounterScans = v
      );
      gate(
         builder.comment(
               "Only let those twenty seven handlers run every this many ticks on the server. Stock runs all of them every tick for every player forever, including long after every animal has been met. A toast can appear up to interval minus one ticks later than stock. Set to 1 for stock behaviour."
            )
            .defineInRange("encounterScanInterval", 5, 1, 40),
         1,
         v -> cncEncounterScanInterval = v
      );
      gate(
         builder.comment("Skip the mod's twenty eight way instanceof chain for entities that are not its own.").define("skipForeignEntityAnimations", true),
         v -> cncSkipForeignEntityAnimations = v
      );
      gate(
         builder.comment(
               "Stop the mod's twenty eight mobs from resizing themselves once per tick for no reason. Their hitbox only ever changes with baby state, which the game already refreshes on its own."
            )
            .define("skipRedundantDimensionRefresh", true),
         v -> cncSkipRedundantDimensionRefresh = v
      );
      gate(
         builder.comment(
               "Only run the caribou trample check while a caribou is actually loaded. Stock builds a box, an entity scan, a comparator and a sorted stream for every living entity in the world every tick, whether or not the mod's caribou exists."
            )
            .define("gateCaribouDashScan", true),
         v -> cncGateCaribouDashScan = v
      );
      gate(
         builder.comment(
               "Look for a nearby wechuge once per client tick instead of four times per rendered frame. The fog colour and fog distance handlers each run two entity scans every frame just to ask whether one is close by."
            )
            .define("cacheWechugeFogScan", true),
         v -> cncCacheWechugeFogScan = v
      );
      gate(
         builder.comment(
               "Only let the sasquatch decide whether to wear its hidden texture every this many ticks. Stock runs two sixteen block player scans per sasquatch per tick to make that call. Set to 1 for stock behaviour."
            )
            .defineInRange("sasquatchTextureScanInterval", 4, 1, 40),
         1,
         v -> cncSasquatchTextureScanInterval = v
      );
      gate(
         builder.comment(
               "Skip the sasquatch wood knock handler on the client, where its two hundred and sixteen block reads per sasquatch per tick can only end in a sound the client never plays."
            )
            .define("skipClientWoodKnockScan", true),
         v -> cncSkipClientWoodKnockScan = v
      );
      gate(
         builder.comment(
               "Keep the Sobbing screen shader to your own player and to shaders Critters n' Crawlers loaded. Stock reacts to every player it ticks and tears down whatever post effect happens to be running, whether or not the mod put it there."
            )
            .define("fixSobbingShaderStomp", true),
         v -> cncFixSobbingShaderStomp = v
      );
      builder.pop();
      builder.comment("Dynamic Trees patches.").push("dynamictrees");
      gate(
         builder.comment(
               "Read each block once while Dynamic Trees decides whether a leaf can go somewhere. Stock reads the target block three times and the block under it twice for a single yes or no, and the light check under it allocates a fresh position for the block below plus one per smother layer above. This check runs six times per leaf per ageing pass, and a tree generated by world gen ages its whole leaf cluster three times, so it is the single hottest thing the mod does while chunks are being built. The smother scan also stops at the first gap instead of always walking all four layers. Result is identical."
            )
            .define("leanLeafPlacement", true),
         v -> dynamictreesLeanLeafPlacement = v
      );
      gate(
         builder.comment(
               "Reuse one position object and one cell array while Dynamic Trees works out a leaf's hydration from its six neighbours. Stock allocates a six wide cell array plus a fresh BlockPos per side every time, and this runs for every leaf on every hydration update, every leaf ageing pass and every leaf it tries to grow, on both the world gen threads and the server thread. Result is identical."
            )
            .define("leanLeafHydration", true),
         v -> dynamictreesLeanLeafHydration = v
      );
      gate(
         builder.comment(
               "Hand out a prebuilt collision shape for thick trunks instead of building a new one per query. Any branch wider than a full block skips Dynamic Trees' own shape cache and builds a fresh AABB and VoxelShape every single time the game asks for its collision box, which is once per axis per entity per tick for anything walking near a big trunk. There are only sixteen possible widths so they are all built once at load. Result is identical."
            )
            .define("cacheThickTrunkShape", true),
         v -> dynamictreesCacheThickTrunkShape = v
      );
      gate(
         builder.comment(
               "Stop the world gen rot cascade at a branch that did not actually go away. When a freshly generated tree is trimmed, every branch that rots recurses into its same-block neighbours to rot them too, and nothing checks that the block was really removed. A world gen region only accepts writes one chunk around the chunk being decorated but lets you read further out, so once the cascade walks into a neighbouring tree's branches in a chunk it may not write to, the removal is silently refused, the species still reports a rot, and two adjacent stuck branches recurse into each other until the stack overflows and the chunk generation thread dies. This is Dynamic Trees issue 1150 and it is still there in 1.4.11. A branch that is still standing after its rot call is now reported as not rotted, so the walk stops at the write border. Result is identical everywhere the removal succeeds."
            )
            .define("boundedRapidRot", true),
         v -> dynamictreesBoundedRapidRot = v
      );
      builder.pop();
      builder.comment("Skarrier Mobs patches.").push("skarriermobs");
      gate(
         builder.comment("Skip Skarrier Mobs' 17 way instanceof chain for entities that are not its own.").define("skipForeignEntityAnimations", true),
         v -> skarriermobsSkipForeignEntityAnimations = v
      );
      gate(
         builder.comment("Stop the daylight burn handler from rebuilding its entity tag key for every living entity every tick.")
            .define("leanDaylightBurnScan", true),
         v -> skarriermobsLeanDaylightBurnScan = v
      );
      gate(
         builder.comment("Stop the Resisteel tool handler from rebuilding its item tag key for every living entity every tick.")
            .define("leanResisteelToolScan", true),
         v -> skarriermobsLeanResisteelToolScan = v
      );
      gate(
         builder.comment("Stop the Resisteel sword handler from firing a MobEffectEvent.Remove at every living entity every tick.")
            .define("leanResisteelSwordScan", true),
         v -> skarriermobsLeanResisteelSwordScan = v
      );
      gate(
         builder.comment("Stop the Resisteel set handler from writing five NBT values into every living entity every tick.")
            .define("leanResisteelSetTracking", true),
         v -> skarriermobsLeanResisteelSetTracking = v
      );
      gate(
         builder.comment("Replace fourteen sorted region scans that only ask whether a mob's own target is close by with one box test.")
            .define("leanTargetProximityScans", true),
         v -> skarriermobsLeanTargetProximityScans = v
      );
      gate(
         builder.comment("Narrow the rest of the mob region scans to the players, owners, monsters or flore heads their loop bodies actually use.")
            .define("narrowRegionScans", true),
         v -> skarriermobsNarrowRegionScans = v
      );
      builder.pop();
      builder.comment("Lithostitched patches.").push("lithostitched");
      gate(
         builder.comment(
               "Build a template pool's weighted shuffle from primitive arrays instead of rebuilding a boxed entry list three times per jigsaw connector."
            )
            .define("fastTemplateShuffle", true),
         v -> lithostitchedFastTemplateShuffle = v
      );
      gate(
         builder.comment("Merge Lithostitched's biome modifiers into Forge's list once per world load instead of once per biome.")
            .define("cacheBiomeModifierList", true),
         v -> lithostitchedCacheBiomeModifierList = v
      );
      gate(
         builder.comment("Resolve a block swap processor's id to id table to a block to block table once instead of three registry lookups per placed block.")
            .define("cacheBlockSwapMap", true),
         v -> lithostitchedCacheBlockSwapMap = v
      );
      builder.pop();
      builder.comment("Radium patches. These fix or speed up Radium itself and only apply to the exact Radium build they were checked against.").push("radium");
      gate(
         builder.comment(
               "Answer Radium's override search from a per class list of declared methods instead of asking each class in the chain and catching the exception it throws when the method is not there. The first time a block class is analysed, every level of its parent chain used to throw one. The answer is the same and the error handling for classes that cannot be analysed is still Radium's own. Turn it off for stock behaviour."
            )
            .define("noThrowMethodOverrideScan", true),
         v -> radiumNoThrowMethodOverrideScan = v
      );
      builder.pop();
      builder.comment("Forge patches. These touch Forge's own code, so they apply in every pack.").push("forge");
      gate(
         builder.comment(
               "Remember armor texture paths instead of formatting them again for every armor piece on every mob in every frame. Forge builds the path of each worn armor texture with a full string format call each time it is drawn, so a room full of armored piglins or zombies spends a noticeable part of the frame parsing the same format string. With this on each finished path is kept and handed back for the same material, layer and overlay, mods that pick their own armor textures are still asked every time, and the texture that ends up drawn is exactly the same. Client. Turn it off for stock behaviour."
            )
            .define("armorTexturePathCache", true),
         v -> forgeArmorTexturePathCache = v
      );
      builder.pop();
      builder.comment("Punchy patches.").push("punchy");
      gate(
         builder.comment("Remember which resource paths no pack contains, so a repeated miss stops rescanning every loaded pack.")
            .define("cacheResourceStackMisses", true),
         v -> punchyCacheResourceStackMisses = v
      );
      gate(
         builder.comment(
               "Skip Punchy's model debug trace. With Entity Model Features installed Punchy builds a record for every mob it draws, with its registry name, display name and a long text line per model part, and the only thing that reads it is a log line that prints nothing. Client."
            )
            .define("skipEmfDebugTrace", true),
         v -> punchySkipEmfDebugTrace = v
      );
      gate(
         builder.comment(
               "Remember whether an item is on Punchy's hand blacklist instead of building a fresh set of names and matching every blacklist rule against it several times a tick and every frame. Dropped as soon as the blacklist is saved. Client."
            )
            .define("memoBlacklistMatch", true),
         v -> punchyMemoBlacklistMatch = v
      );
      gate(
         builder.comment(
               "Remember Punchy's item blacklist answer for the exact stack in each hand, and its spear charge check for each animation type. With TaCZ installed the per-item memo above stays off because guns are matched by their data, so Punchy rebuilt the key list, cut strings and compiled wildcard patterns for both hands every frame. The answer is reused only while the same stack with the same data is held."
            )
            .define("cacheBlacklistMatch", true),
         v -> punchyCacheBlacklistMatch = v
      );
      gate(
         builder.comment(
               "Remember each item's registry id for Punchy's tuning lookups. Punchy asks the item registry for the id of the held item many times per frame and per tick while it picks a profile, an animation and a tuning entry, and every one of those asks goes through Forge's registry wrapper, which builds a throwaway Optional each time. Item ids never change once the game has loaded, so with this on the id is looked up once per item and reused."
            )
            .define("cacheItemIds", true),
         v -> punchyCacheItemIds = v
      );
      gate(
         builder.comment(
               "Skip the two resource scans at the start of Punchy's reload that list and parse every geo and every block and item model JSON in every pack, twice per launch. Punchy 2.8c keeps the result in two maps that nothing reads. Turn this off if a newer Punchy starts using resource pack geo models. Client."
            )
            .define("skipUnusedGeoScan", true),
         v -> punchySkipUnusedGeoScan = v
      );
      gate(
         builder.comment(
               "Work out the list of active animation pack ids once per resource pack change instead of rebuilding and lowercasing every pack name each time a tuning slot is read. Client."
            )
            .define("memoActiveMixOptions", true),
         v -> punchyMemoActiveMixOptions = v
      );
      gate(
         builder.comment(
               "Merge an item's custom animation list with the default list once instead of on every lookup. Stock builds a fresh map of every default entry each time, lowercasing and rebuilding each entry's key and serialising the selectors of every interaction entry with a new Gson, several times a tick and every frame. The merged list is shared between callers, which only read it. Client."
            )
            .define("memoAnimationMerge", true),
         v -> punchyMemoAnimationMerge = v
      );
      gate(
         builder.comment(
               "Remember whether an item is a spear by its class and by its registry name instead of lowercasing both names every time Punchy picks a tool kind. Client."
            )
            .define("memoSpearChecks", true),
         v -> punchyMemoSpearChecks = v
      );
      gate(
         builder.comment(
               "Remember that Better Combat has no client class of the name Punchy looks for. With such a Better Combat version Punchy searches for that class again every client tick and fails each time; with this on the first failure is kept and thrown again. Client."
            )
            .define("memoMissingClientClass", true),
         v -> punchyMemoMissingClientClass = v
      );
      builder.pop();
      builder.comment("AllTheLeaks patches.").push("alltheleaks");
      gate(
         builder.comment(
               "Skip the full garbage collection AllTheLeaks forces on every second crash report. Mods that catch errors and keep the game running write crash reports during play, and each forced collection froze the game for over half a second. The leak list in the report may then count objects that were about to be collected."
            )
            .define("skipCrashReportGc", true),
         v -> alltheleaksSkipCrashReportGc = v
      );
      gate(
         builder.comment(
               "Skip the full garbage collection AllTheLeaks forces every time a world closes. Leaving a singleplayer world waits for it, and with a pack this size one forced collection takes a second or more. The memory is freed by the normal collector anyway; AllTheLeaks only uses the forced one to make its leak counts cleaner. Both sides."
            )
            .define("skipServerStopGc", true),
         v -> alltheleaksSkipServerStopGc = v
      );
      builder.pop();
      builder.comment("Placebo patches.").push("placebo");
      gate(
         builder.comment(
               "Skip the event object and event bus dispatch Placebo builds on every single ItemStack enchantment level lookup while nothing is listening to GetEnchantmentLevelEvent. The enchantment map is still handed back as a fresh copy, exactly like Placebo does, so callers that change it or rely on its order see no difference."
            )
            .define("skipEmptyEnchantmentEvent", true),
         v -> placeboSkipEmptyEnchantmentEvent = v
      );
      builder.pop();
      builder.comment("Elysium API patches.").push("elysiumapi");
      gate(
         builder.comment("Answer a repeated climate sample for the same position from a one entry cache.").define("memoClimateSample", true),
         v -> elysiumapiMemoClimateSample = v
      );
      gate(
         builder.comment(
               "With TerraBlender installed, ElysiumAPI works out every overworld and nether biome lookup itself to see whether one of its biome replacers applies, and when none does it lets the lookup carry on, so TerraBlender works out the same biome a second time: the climate sample, the region choice and the biome tree search all run twice. ElysiumAPI also asked the mod loader whether TerraBlender is installed, copied its replacer registry into a new list and built a new random generator and set on every lookup. With this on the biome is worked out once, with the same TerraBlender call, and handed back directly, and the replacers are checked without the throwaway objects. Same biomes, same replacements. Server."
            )
            .define("resolveBiomeOnce", true),
         v -> elysiumapiResolveBiomeOnce = v
      );
      gate(
         builder.comment(
               "Remember which Elysium sound transformer applies to each block. Elysium searched its whole transformer registry with a fresh stream every time any block was asked for its sound, which happens constantly while chunks are meshed and entities walk. The answer is worked out again after a world change or a tag reload."
            )
            .define("cacheSoundTransformers", true),
         v -> elysiumapiCacheSoundTransformers = v
      );
      builder.pop();
      builder.comment("Balm patches.").push("balm");
      gate(
         builder.comment("Stop rebuilding a block state's toString on every quad request.").define("memoDynamicModelKeys", true),
         v -> balmMemoDynamicModelKeys = v
      );
      gate(
         builder.comment(
               "Remember which config file belongs to each Balm config class instead of working it out again on every read. Every Balm mod reads its settings through getActive, and each of those reads asks the JVM for the class annotation, builds a brand new ResourceLocation out of the same two strings, validating both character by character, and allocates a lambda before it even looks in the map that already holds the answer. Waystones does that twice per waystone per frame from its block renderer and Cooking for Blockheads does it up to a dozen times per oven per tick, so it adds up across a pack. With this on the identifier is worked out once per class and the config object is looked up straight out of Balm's own map, and only if it is missing there does the stock path run. Turn it off for stock behaviour."
            )
            .define("cacheConfigIdentifier", true),
         v -> balmCacheConfigIdentifier = v
      );
      builder.pop();
      builder.comment("Moonlight Lib patches.").push("moonlight");
      gate(
         builder.comment("Skip Moonlight's custom map marker refresh on maps that have no markers.").define("skipEmptyMapMarkerScan", true),
         v -> moonlightSkipEmptyMapMarkerScan = v
      );
      builder.pop();
      builder.comment("Wither Reincarnated patches.").push("witherreincarnated");
      gate(
         builder.comment(
               "Answer \"is this mob possessed\" from a remembered reference instead of looking the capability up again. The mod asks this on every team check, ally check, attack check and wander check of every mob. Mobs with nothing going on also skip the possession tick."
            )
            .define("fastPossessionChecks", true),
         v -> wrFastPossessionChecks = v
      );
      gate(
         builder.comment(
               "While no Wither is loaded, skip the box search every mob runs to look for a Wither to flee from, and the client's scans of every entity for Wither music and for the Wither glow it draws every frame."
            )
            .define("skipIdleWitherScans", true),
         v -> wrSkipIdleWitherScans = v
      );
      gate(
         builder.comment(
               "Let go of a Wither's animation state once the client stops tracking it. The mod keeps every Wither it has ever animated in a map it never empties, and each one holds on to the whole world it was in, so after a fight and a dimension change or a trip back to the title screen the old world stays in memory. With this on a Wither is dropped from that map when it leaves the client world, and the map is emptied when you leave the world. Client."
            )
            .define("fixAnimationLeak", true),
         v -> wrFixAnimationLeak = v
      );
      builder.pop();
      builder.comment("Cosmetic Armor Reworked patches.").push("cosmeticarmor");
      gate(
         builder.comment(
               "Keep each player's armour restore queue on the player instead of in a weak keyed Guava cache. The cache is looked up twice per rendered player per frame plus twice more for the held item and the arm, and every lookup pays a hash and a segment read."
            )
            .define("perPlayerRestoreQueue", true),
         v -> cosmeticarmorPerPlayerRestoreQueue = v
      );
      builder.pop();
      builder.comment("Immersive Weathering patches.").push("immersiveweathering");
      gate(
         builder.comment(
               "Work out whether stone, cobblestone and bricks should start mossing or cracking without the throwaway Random, maps, lists and pairs Immersive Weathering builds on every neighbor update. Same answer for every block."
            )
            .define("fastSpread", true),
         v -> immersiveweatheringFastSpread = v
      );
      gate(
         builder.comment(
               "Look block growths up from a table built on reload instead of wrapping them in Optionals and a memoized biome on every random tick, and skip growths that can never fire."
            )
            .define("growthTable", true),
         v -> immersiveweatheringGrowthTable = v
      );
      gate(
         builder.comment(
               "Roll once for a whole row of growths on a randomly ticked block instead of once per growth. Every growth still fires at the same odds. Needs growthTable."
            )
            .define("oneChanceRoll", true),
         v -> immersiveweatheringOneChanceRoll = v
      );
      gate(
         builder.comment(
               "Scan the area around a growth from a cached offset table with no BlockPos list, stream or shuffle copies. Same blocks in the same order."
            )
            .define("areaScan", true),
         v -> immersiveweatheringAreaScan = v
      );
      gate(
         builder.comment("Run lava generators like basalt and burnt moss without the EnumMap, lambdas and suppliers made on every lava update.")
            .define("leanFluidGenerators", true),
         v -> immersiveweatheringLeanFluidGenerators = v
      );
      gate(
         builder.comment("Remember the faded leaf pile colour instead of converting it through LAB space for every tinted quad. Client.")
            .define("leafPileTint", true),
         v -> immersiveweatheringLeafPileTint = v
      );
      builder.pop();
      builder.comment("L_Ender's Cataclysm patches.").push("cataclysm");
      gate(
         builder.comment("Run the camera shake entity scan once per tick instead of once per frame. Client.").define("cacheShakeScan", true),
         v -> cataclysmCacheShakeScan = v
      );
      gate(
         builder.comment(
               "Skip the keyframe pass of Ignis, the Leviathan, the Ancient Remnant, the Ender Guardian and the Amethyst Crab while they are not attacking. Their animation code is so large that Java never compiles it, so every frame it walks through hundreds of attack keyframes one by one just to find out that none of them is playing. With this on, when the boss is between attacks it still resets its pose exactly as before and then stops, because every one of those keyframe steps does nothing without an attack playing. Idle movement, head turning and breathing are done elsewhere and are not touched. Client. Turn it off for stock behaviour."
            )
            .define("skipIdleAnimate", true),
         v -> cataclysmSkipIdleAnimate = v
      );
      gate(
         builder.comment(
               "Stop the Ignis and Ignited Revenant shield layers, and the Harbinger's powered shield, working out the whole boss pose a second time each frame. Ignis and the Revenant keep a second copy of their model just for the shield and ran the full animation on it again with the same inputs, and the Harbinger re-ran its animation on its own model. With this on the shield copy takes the pose the main model already worked out, and the Harbinger keeps the pose it already has, so the shields sit and move exactly as before. Client. Turn it off for stock behaviour."
            )
            .define("reuseLayerPose", true),
         v -> cataclysmReuseLayerPose = v
      );
      gate(
         builder.comment(
               "Reset the pose of Scylla, the Maledictus, the Netherite Monstrosity, the Aptrgangr, the Draugrs and the other newer Cataclysm models with a plain loop. Each of them rebuilt a chain of Java streams over every part of the model, every frame, only to put each part back to its starting pose. With this on the same parts are reset the same way by walking the model directly. Client. Turn it off for stock behaviour."
            )
            .define("leanPoseReset", true),
         v -> cataclysmLeanPoseReset = v
      );
      gate(
         builder.comment(
               "Stop the Maledictus' hand circles creating their texture name twice every frame. With this on one shared name is used, which finds the same render type. Client. Turn it off for stock behaviour."
            )
            .define("cacheCicleTexture", true),
         v -> cataclysmCacheCicleTexture = v
      );
      gate(
         builder.comment(
               "Look up the light under the Leviathan's tongue and the Tidal Claws tentacle once per block instead of once per segment. Both are drawn as up to 128 short segments, each reading the light of the block it is in, and most of them sit in the same few blocks. With this on a block's light is read once per draw and reused for the other segments in it, so the tongue and tentacle are lit exactly the same. Client. Turn it off for stock behaviour."
            )
            .define("cacheTentacleLight", true),
         v -> cataclysmCacheTentacleLight = v
      );
      gate(
         builder.comment(
               "Fix a memory leak in Cataclysm's lightning effects. The Boltstrike, the death laser beam, the Maledictus hand lightning and Scylla's anchor and eye sparks remember a lightning effect for every entity they ever drew, and that memory holds on to the entity itself, so every bolt and beam from every fight stays in memory, and after you change worlds it keeps the whole old world loaded too. With this on, before drawing, the effects of entities that are gone or in another world are forgotten. Nothing that is still on screen changes. The one difference is a boss or bolt that leaves your view distance and comes back: stock would also keep drawing the leftover lightning of its earlier visit next to the new one. Client. Turn it off for stock behaviour."
            )
            .define("pruneLightningRenders", true),
         v -> cataclysmPruneLightningRenders = v
      );
      gate(
         builder.comment(
               "Only search for victims on the ticks where Cataclysm's area attacks can actually hurt something. The Sandstorm, Ignis's Flame Strike, the Ashen Breath, the Earthquake shockwave, the Phantom Halberd and the Void Rune each search the area around them every tick (the Sandstorm and Flame Strike on your client too), then skip every mob they found unless it is one of their damage ticks, which is every 3rd, 5th or 10th tick. With this on the search is skipped on the ticks where nothing could be hit, so they hit the same mobs on the same ticks for the same damage. Both sides. Turn it off for stock behaviour."
            )
            .define("scanOnlyOnDamageTicks", true),
         v -> cataclysmScanOnlyOnDamageTicks = v
      );
      gate(
         builder.comment(
               "Stop the Harbinger's and Prowler's death laser and the baby Leviathan's mini abyss blast searching for mobs along the beam on your client. Every tick the beam is on, your client did the same mob search as the server and threw the list away, because only the server deals the damage. With this on your client still traces the beam against blocks, so the beam and its impact sparks look exactly the same. Client. Turn it off for stock behaviour."
            )
            .define("skipClientBeamEntityScan", true),
         v -> cataclysmSkipClientBeamEntityScan = v
      );
      gate(
         builder.comment(
               "Stop the death laser reading 216 blocks around its impact point every tick looking for an EMP block when there is none nearby. With this on it first checks the list of block types each 16x16x16 piece of the world holds, and only reads the blocks one by one when an EMP block could be there, so EMPs are switched off exactly as before. Server. Turn it off for stock behaviour."
            )
            .define("skipEmpScanWithoutEmp", true),
         v -> cataclysmSkipEmpScanWithoutEmp = v
      );
      gate(
         builder.comment(
               "Make the Tidal Claws tentacle compare distances before tracing a line of sight when it picks its next target to chain to. It traced a line to every candidate, even ones further away than the best target already found, which can never be picked. With this on those are skipped without the trace, so the tentacle picks the same target. Server. Turn it off for stock behaviour."
            )
            .define("tentacleDistanceBeforeSight", true),
         v -> cataclysmTentacleDistanceBeforeSight = v
      );
      gate(
         builder.comment(
               "Stop every Wither Homing Missile sending an update packet to every nearby player every tick. The missile counts down its fuse in data that is synced to clients, so each tick of the countdown went out over the network, but nothing on the client ever looks at the fuse. With this on the server keeps counting down the same way and saves it the same way, it just does not send it. Server. Turn it off for stock behaviour."
            )
            .define("unsyncedMissileFuse", true),
         v -> cataclysmUnsyncedMissileFuse = v
      );
      gate(
         builder.comment(
               "Fix a small memory leak from the Ancient Remnant's sandstorms. Your client keeps each sandstorm's wind sound in a list and only removes it when the storm runs out of time by itself, so a storm that vanishes early (the boss died, or you walked away) stayed in that list along with the storm and the whole world it was in, even after you left that world. With this on the entry is removed when the storm is removed. The sound already stops at that moment, so nothing you hear changes. Client. Turn it off for stock behaviour."
            )
            .define("sandstormSoundCleanup", true),
         v -> cataclysmSandstormSoundCleanup = v
      );
      gate(
         builder.comment(
               "Stop every living thing in the game paying for Cataclysm's ability checks every tick. Cataclysm runs a tick handler on every mob, animal, villager and player, on both the server and your client, that looks up three of its abilities (the Tidal Claws hook, the shield charge and the Soul Render rush) and asks for each one twice, which walks the entity's whole list of attached mod data six times per entity per tick, even though those abilities are idle more than 99.9% of the time. With this on each entity remembers where its Cataclysm data lives the first time it is asked for, and every later lookup is a single field read. The same data object comes back, so every ability behaves exactly as before, and dead or removed entities still get nothing. Turn it off for stock behaviour."
            )
            .define("cacheCapabilities", true),
         v -> cataclysmCacheCapabilities = v
      );
      gate(
         builder.comment(
               "Stop Cataclysm building a whole new item renderer every time one of its 3D items is drawn. Shields, gauntlets, spears, bows, altars and the other modelled items each made a fresh renderer per draw, which creates seven block entities (firing seven Forge capability events), re-bakes three skull models and builds eight texture names, every frame, for your hotbar, your hand, other players' hands, item frames, dropped items and every slot of an open inventory or JEI. With this on one renderer is made and reused, and it re-bakes its skulls when resource packs reload just like before, so the items look exactly the same. Client."
            )
            .define("shareItemRenderer", true),
         v -> cataclysmShareItemRenderer = v
      );
      gate(
         builder.comment(
               "Stop every Cataclysm boss sending a stop the music packet to everyone near it twenty times a second. Each boss with a theme sends either play or stop to all players within tracking range every single tick, even while it is asleep in its arena, so an idle boss floods nearby clients with stop messages that do nothing after the first one. With this on the stop message is sent once each time the music should end and repeats are skipped, which changes nothing a client hears because a client only reacts to stop for the boss it is currently playing, and only a play message can make a boss that. Play messages still go out every tick during the fight exactly as before. Server."
            )
            .define("bossMusicOnChange", true),
         v -> cataclysmBossMusicOnChange = v
      );
      gate(
         builder.comment(
               "Make Cataclysm's no ores, lakes, geodes, lichen, magma or basalt inside my structures check cheap when there is no Cataclysm structure nearby. Cataclysm checks every ore vein, glow lichen, sculk vein, lake, geode and delta that world generation places, hundreds per chunk, and every check built throwaway lists for each of its structures even though the chunk almost never has a reference to them. With this on a chunk with no reference to the structure answers no structure straight away, which is the answer the full check gives, and chunks that do have one go through the original check. World generation."
            )
            .define("fastStructureCheck", true),
         v -> cataclysmFastStructureCheck = v
      );
      gate(
         builder.comment(
               "Let vanilla reject a basalt column spot before Cataclysm's structure check runs. In basalt deltas the column feature probes thousands of spots per chunk, and Cataclysm checks for its Nether structures on every probe before vanilla's own one block test, even though its check can only ever turn the answer into no. With this on vanilla's test runs first and a spot it rejects is rejected right away. Spots vanilla accepts still go through Cataclysm's check, so columns generate exactly as before. World generation."
            )
            .define("basaltPrecheck", true),
         v -> cataclysmBasaltPrecheck = v
      );
      gate(
         builder.comment(
               "Stop Cataclysm firing an arm pose event twice per frame for every player, zombie, skeleton and other humanoid on screen. The event exists so that holding two Annihilators or two Immolators, or two Obliterators from Travel Optics, can raise both arms while using them, and every listener in the pack only acts when the entity is using an item with something in its offhand. With this on the event is only built and sent in that case, so those poses look exactly the same. Client."
            )
            .define("skipIdleArmPoseEvent", true),
         v -> cataclysmSkipIdleArmPoseEvent = v
      );
      gate(
         builder.comment(
               "Stop an exception being thrown and caught every time any living entity is loaded. Cataclysm's Tidal Claws data reads a saved tentacle id that is almost never there, and reading a missing id throws an error that is then quietly swallowed, on every chunk load, login and dimension change for every mob in it. With this on the read is skipped when the id is not saved, and everything else loads exactly as before. Turn it off for stock behaviour."
            )
            .define("quietTentacleLoad", true),
         v -> cataclysmQuietTentacleLoad = v
      );
      gate(
         builder.comment(
               "Only search for nearby mobs when the Monstrous Helm can actually knock them back. While you wear the helm it searched a box around you every tick and then threw the result away unless you were at half health or less and the ability was off cooldown. With this on the search only happens in that case, so the knockback hits exactly the same mobs. Both sides."
            )
            .define("lazyMonstrousHelmScan", true),
         v -> cataclysmLazyMonstrousHelmScan = v
      );
      gate(
         builder.comment(
               "Stop Deeplings re-checking their swimming size every tick when nothing changed. Every Deepling, Angler, Brute, Priest and Warlock tested a collision box around itself and then rebuilt its hitbox and posted a size event every single tick, on both sides, even while it stayed swimming or stayed walking. With this on that work only happens when the swim state still has to flip or the stored size no longer matches, so Deeplings switch between swimming and walking at exactly the same moments. Both sides. Turn it off for stock behaviour."
            )
            .define("leanDeeplingSwimRefresh", true),
         v -> cataclysmLeanDeeplingSwimRefresh = v
      );
      gate(
         builder.comment(
               "Let Deeplings skip their search for a Coralssus to ride when they cannot ride anyway. Each Deepling's ride goal searched a 30 block box for Coralssus several times a second before checking that it was not already riding and not drying out, which is almost always the case. With this on those two checks come first, so they mount exactly the same Coralssus. Server. Turn it off for stock behaviour."
            )
            .define("deeplingRideCheckFirst", true),
         v -> cataclysmDeeplingRideCheckFirst = v
      );
      gate(
         builder.comment(
               "Let the Coral Golem and Coralssus skip a collision test whose answer cannot matter. Every tick they tested a collision box and only then looked at whether they were already in the swim state they were about to set. With this on the swim state is looked at first, so they switch between swimming and walking at exactly the same moments. Both sides. Turn it off for stock behaviour."
            )
            .define("swimCheckFirst", true),
         v -> cataclysmSwimCheckFirst = v
      );
      gate(
         builder.comment(
               "Make the Leviathan's Dimensional Rift block breaking much cheaper. A rift scans a 31 by 31 by 31 cube, almost 30000 blocks, every tick for its whole 15 second life, reading two blocks, a block entity and creating two positions at every spot. With this on empty air chunk sections are skipped outright, each block is read once instead of twice, and the block entity is only looked up where it decides anything, so exactly the same blocks are torn out in the same order with the same random rolls. Server. Turn it off for stock behaviour."
            )
            .define("leanRiftBlockBreaking", true),
         v -> cataclysmLeanRiftBlockBreaking = v
      );
      gate(
         builder.comment(
               "Stop the Ancient Remnant and the Clawdian working out where their feet should land on the server. Their leg solver probes the blocks under each leg every tick so the model can plant its feet, and it ran on the server too, where nothing ever reads the result. With this on it only runs on the client, so the feet look exactly the same. Server. Turn it off for stock behaviour."
            )
            .define("skipServerLegSolver", true),
         v -> cataclysmSkipServerLegSolver = v
      );
      gate(
         builder.comment(
               "Remember which dimension a Cataclysm boss calls home. Every tick an idle boss checks whether it should walk home, and every time it re-parses its saved dimension name and looks the dimension key up again. With this on the parsed name is kept until the saved name changes, so bosses return home exactly as before. Server. Turn it off for stock behaviour."
            )
            .define("cacheHomeDimension", true),
         v -> cataclysmCacheHomeDimension = v
      );
      builder.pop();
      builder.comment("Legendary Monsters patches.").push("legendarymonsters");
      gate(
         builder.comment("Run the camera shake and dynamic zoom entity scans once per tick instead of once per frame. Client.").define("cacheShakeScan", true),
         v -> legendarymonstersCacheShakeScan = v
      );
      gate(
         builder.comment(
               "Ticks between boss music state broadcasts. Every loaded boss with music sends a packet to every player on the server on every tick, so 20 packets per second per boss per player even when nothing changed. A state change is still sent immediately; this only limits the repeats that let players who moved in or out of hearing range resync. 1 restores the stock every tick behaviour."
            )
            .defineInRange("bossMusicInterval", 10, 1, 200),
         1,
         v -> legendarymonstersBossMusicInterval = v
      );
      gate(
         builder.comment(
               "Skip the dynamic camera zoom listener. It scans for zoom entities every frame and then throws away the only value it computes, so the eight view clip raycasts behind that value change nothing. Client."
            )
            .define("skipDeadZoomWork", true),
         v -> legendarymonstersSkipDeadZoomWork = v
      );
      gate(
         builder.comment(
               "Skip the camera shake listener when there is no client player instead of reading its tick count first, which is a null dereference placed above the mod's own null check. Client."
            )
            .define("guardCameraNullPlayer", true),
         v -> legendarymonstersGuardCameraNullPlayer = v
      );
      gate(
         builder.comment(
               "Fix the Annihilator Leggings shockwave roll. The mod multiplies a full range random int by 100 and compares it to 25, which overflows and fires about half the time instead of the intended quarter."
            )
            .define("fixAnnihilatorProcChance", true),
         v -> legendarymonstersFixAnnihilatorProcChance = v
      );
      gate(
         builder.comment(
               "How often, in ticks, a Somber Trapdoor sends its hint to the action bar of a player standing next to it. Stock sends it on every tick the player is in range, and the client keeps a message on screen for 60 ticks after the last one, so every few ticks looks the same; when the player walks away the text goes at most this many ticks minus one earlier. 1 sends it every tick like stock."
            )
            .defineInRange("somberTrapdoorMessageInterval", 4, 1, 10),
         1,
         v -> legendarymonstersSomberTrapdoorMessageInterval = v
      );
      builder.pop();
      builder.comment("AmbientSounds patches.").push("ambientsounds");
      gate(
         builder.comment("Work out whether a biome matches a region's biome patterns once instead of running the regex every client tick. Client.")
            .define("memoBiomeMatch", true),
         v -> ambientsoundsMemoBiomeMatch = v
      );
      builder.pop();
      builder.comment("Alex's Mobs patches.").push("alexsmobs");
      gate(
         builder.comment("Stop attaching the snow leopard and tiger avoidance goals to every creeper.").define("skipCreeperAvoidGoals", true),
         v -> alexsmobsSkipCreeperAvoidGoals = v
      );
      gate(
         builder.comment("How often a vanilla spider may scan for Alex's Mobs flies, in goal evaluations.").defineInRange("spiderFlyScanInterval", 10, 1, 200),
         1,
         v -> alexsmobsSpiderFlyScanInterval = v
      );
      gate(
         builder.comment("Release the level keyed maps Alex's Mobs never clears, when a server stops.").define("releaseLevelMaps", true),
         v -> alexsmobsReleaseLevelMaps = v
      );
      gate(
         builder.comment(
               "Skip the crow crop-circling and pumpkin-avoid block scans (up to 67k block reads each) when no chunk section in range can hold a matching block."
            )
            .define("crowScanPrecheck", true),
         v -> alexsmobsCrowScanPrecheck = v
      );
      builder.pop();
      builder.comment("Alex's Caves patches.").push("alexscaves");
      gate(
         builder.comment("Stop recomputing Alex's Caves' cave biome placement 96 times per column.").define("memoRareBiomeQuads", true),
         v -> alexscavesMemoRareBiomeQuads = v
      );
      gate(
         builder.comment("Answer Alex's Caves' duplicate climate sample from a one entry cache.").define("memoClimateSample", true),
         v -> alexscavesMemoClimateSample = v
      );
      gate(
         builder.comment("Look for screen shaking mobs once per tick instead of once per frame.").define("cacheShakeScan", true),
         v -> alexscavesCacheShakeScan = v
      );
      gate(
         builder.comment(
               "Look up the biomes around the camera once per tick for Alex's Caves' sky, fog and light colours. It asked for the same 216 biome spots six times every tick, one round per colour. The colours come out exactly the same. Client."
            )
            .define("biomeSampleTickCache", true),
         v -> alexscavesBiomeSampleTickCache = v
      );
      gate(
         builder.comment(
               "Alex's Caves replaces the whole entity movement collision step to add magnet block collisions, which also throws away Radium's faster entity collision lookup. Every moving entity then checks every nearby entity, item drops included, on both client and server. Keep Alex's Caves' step but ask Radium for the entity collisions, the same way Radium does for unmodified movement. Same collisions, far fewer entity checks."
            )
            .define("radiumEntityCollisions", true),
         v -> alexscavesRadiumEntityCollisions = v
      );
      gate(
         builder.comment(
               "Find nearby attracting and repelling magnets with one point of interest search instead of two for every magnetic entity on every tick. Server."
            )
            .define("singleMagnetQuery", true),
         v -> alexscavesSingleMagnetQuery = v
      );
      gate(
         builder.comment(
               "When every cave biome is set to disabled_completely in alexscaves_biome_generation, skip Alex's Caves' cave biome placement check on every biome lookup in every dimension. It can never place anything then. Worldgen."
            )
            .define("skipDisabledBiomeHook", true),
         v -> alexscavesSkipDisabledBiomeHook = v
      );
      gate(
         builder.comment(
               "Skip Alex's Caves' cave biome placement check on every biome lookup in dimensions that none of the alexscaves_biome_generation files list under dimensions. It can never place a cave biome there, and it was taking about a quarter of the worldgen time in space dimensions like the Moon. Worldgen."
            )
            .define("skipUnlistedDimensionHook", true),
         v -> alexscavesSkipUnlistedDimensionHook = v
      );
      gate(
         builder.comment(
               "End a cave map search right away when its biome is disabled_completely and the map is used outside the Alex's Caves dimensions, instead of sampling up to cave_map_search_attempts spots that can never match. Server."
            )
            .define("skipDeadCaveMaps", true),
         v -> alexscavesSkipDeadCaveMaps = v
      );
      gate(
         builder.comment(
               "With Dimensions of Alex's Caves installed, underground cabin chests keep rolling cave tablet and cave book loot for every cave, even the ones disabled_completely in the overworld, since the caves are still reachable through their dimensions."
            )
            .define("cabinLootWithDimensions", true),
         v -> alexscavesCabinLootWithDimensions = v
      );
      builder.pop();
      builder.comment("Architectury API patches.").push("architectury");
      gate(
         builder.comment(
               "Call Architectury event listeners through reflection directly instead of building a new MethodHandle for every listener on every event. Tick, entity and player events all go through this."
            )
            .define("directEventDispatch", true),
         v -> architecturyDirectEventDispatch = v
      );
      builder.pop();
      builder.comment("Vanilla patches. These are the only patches here that are not aimed at a specific mod.").push("vanilla");
      gate(
         builder.comment(
               "When a world is closed, drop the references other mods keep to it (Citadel, Copycats, KubeJS, Opposing Force, Xaero's config library, Simply Swords, Subtle Effects). Without this the last world stays in memory on the title screen and next to the new world after rejoining."
            )
            .define("releaseClosedWorld", true),
         v -> releaseStoppedServer = v
      );
      gate(
         builder.comment(
               "Spread the client tick of mobs over the next few frames instead of doing all of them inside the one frame that runs the tick. The client tick already makes one frame out of every twenty several milliseconds longer than the rest, and with many mobs around most of that is mob ticks, so those frames are the 1% lows. A mob that has not had its tick yet is drawn exactly where the tick starts it, so nothing moves differently on screen. Every mob still ticks once per tick, all of them before the next tick starts. The player, the camera, riders and ridden mobs tick as before. Client."
            )
            .define("spreadEntityTicks", true),
         v -> vanillaSpreadEntityTicks = v
      );
      gate(
         builder.comment(
               "With spreadEntityTicks on, spread the client ticks of dropped items, experience orbs, arrows and thrown items the same way. Each of these is drawn from values its tick interpolates between, so drawing it exactly where its tick starts it shows the same position, spin and bob. After a fight there can be dozens of drops on the ground, each moving on the client every tick. Client."
            )
            .define("spreadMoreEntityTicks", true),
         v -> vanillaSpreadMoreEntityTicks = v
      );
      gate(
         builder.comment(
               "Fancy World Animations draws every swinging lantern and chain in the loaded world from scratch each frame. Write those blocks straight into the block buffer in its own layout, all at once at the end, instead of one quad at a time through the generic model path. The picture is identical. Not used with a shader pack. Client."
            )
            .define("fastFancyWorldAnimations", true),
         v -> FwaFastQuads.enabled = v
      );
      gate(
         builder.comment(
               "Fancy World Animations swings every lantern and chain up to 256 blocks away, which costs most of the frame in villages and castles. Lanterns and chains farther than this many blocks are drawn as normal still blocks with the rest of the terrain, which costs nothing per frame; closer ones swing as before. At this distance the swing is about a pixel. 0 swings all of them. Client."
            )
            .defineInRange("fancyWorldAnimationsSwingDistance", 64, 0, 256),
         0,
         v -> {
            FwaLod.enabled = v > 0;
            FwaLod.distance = v;
         }
      );
      builder.pop();
      builder.comment("Distant Horizons patches.").push("distanthorizons");
      gate(
         builder.comment(
               "Drop Distant Horizons' biome wrapper caches when it unloads its world. Those caches are static, are never cleared, and are keyed on the biome registry objects the server hands out on join, so every world you leave keeps its whole biome registry alive for the rest of the session. It also means the LOD tint colours after a world change are still resolved against the previous world's biomes."
            )
            .define("clearBiomeCachesOnUnload", true),
         v -> distanthorizonsClearBiomeCachesOnUnload = v
      );
      gate(
         builder.comment(
               "Remember the last biome colour while Distant Horizons blends the biome tint of an LOD block. At the default blend radius of three the blend samples forty nine neighbours per tinted block and looks each one's colour up through three concurrent hash maps, and neighbouring blocks are almost always in the same biome. Result is identical."
            )
            .define("memoBiomeBlendColors", true),
         v -> distanthorizonsMemoBiomeBlendColors = v
      );
      gate(
         builder.comment(
               "Remember the last biome while Distant Horizons converts a chunk column into an LOD. Biomes are stored per four blocks but the converter asks for one per block going down the whole column, so three out of four lookups repeat the previous answer. Result is identical."
            )
            .define("cacheChunkBiomeLookup", true),
         v -> distanthorizonsCacheChunkBiomeLookup = v
      );
      builder.pop();
      builder.comment("Celestisynth patches.").push("celestisynth");
      gate(
         builder.comment(
               "Hand back the Celestisynth entity capability out of a field on the entity instead of walking the capability dispatcher on every question. Every living entity in the game carries this capability, and the mod asks for it from isInvisible, isInvisibleTo, the living tick listener, the entity renderer, the living entity renderer and the render layer hook, so a single mob pays for it several times per tick on both sides and several more times per frame while it is on screen. Each of those asks walked every capability provider attached to the entity, which in a large modpack is dozens of them. The cached handle is dropped and looked up again whenever it stops being valid, so entities that are removed, revived or have their capabilities reattached still get the live one."
            )
            .define("fastCapabilityLookup", true),
         v -> celestisynthFastCapabilityLookup = v
      );
      builder.pop();
      builder.comment("Hexerei patches.").push("hexerei");
      gate(
         builder.comment(
               "Wrap Hexerei's connected texture block models the first time each one is asked for instead of all at once while the models are baked. Hexerei looks up every block state model of its connected blocks when the model event fires, which with ModernFix's dynamic resources forces every one of them to be baked at launch, over a second and a half. With this on, each swap is queued and runs the first time that model is read, replaced or removed, with the same base model and the same wrapper, and everything else that touches those entries finishes the queued swap first. Only applies with ModernFix dynamic resources. Client. Turn it off for stock behaviour."
            )
            .define("lazyModelSwaps", false),
         v -> hexereiLazyModelSwaps = v
      );
      builder.pop();
      builder.comment("Companions patches.").push("companions");
      gate(
         builder.comment(
               "Only remember players and the mod's own entities in the Companions entity tracker. The mod puts a weak reference into a static map for every single entity that joins a server level and takes it back out when it leaves, so every arrow, item, experience orb and vanilla mob on the whole server pays a UUID hash, an allocation and a concurrent map write on spawn and another on removal, and the map is as large as the entity count of the world. The only things ever looked back up out of it are players, dinamos, shades and the mod's own summons, so everything else is tracked for nothing. With this on the map holds just those, and any entity that is skipped is simply not in it, exactly as if it had already been removed."
            )
            .define("leanEntityTracker", true),
         v -> companionsLeanEntityTracker = v
      );
      gate(
         builder.comment(
               "Collapse the tesla network distance rebuilds down to at most one per server tick. Registering a tesla block, unregistering one, adding or removing a wire and indexing a dinamo all kick off a full rebuild of the whole dimension's tesla graph, and that rebuild walks every connected component, runs a breadth first search from every generator and, for each entity node it reaches, scans the entire incoming edge map to find that node's outgoing edges. Every tesla block entity registers itself the moment its chunk loads, so walking back into a base with fifty coils and pillars is fifty whole graph rebuilds in the same tick. With this on the rebuilds are marked instead of run and one rebuild happens at the end of the tick, so a chain's distance and its power cut off can be one tick behind a wire being cut or a block being placed."
            )
            .define("deferTeslaRebuild", true),
         v -> companionsDeferTeslaRebuild = v
      );
      gate(
         builder.comment(
               "Ticks between sweeps of the tesla network for block entities that no longer exist. The network only ever drops a block entity when its block is broken, so every tesla block entity that goes away with its chunk stays in the network's map for the rest of the session, holding the block entity and through it the level it belonged to, and still taking part in every distance rebuild. The sweep drops the entries whose block entity has been removed or has lost its level, which also means a tesla chain that runs through chunks nobody has loaded stops counting as connected until those chunks come back. 0 turns the sweep off."
            )
            .defineInRange("teslaPruneInterval", 200, 0, 24000),
         0,
         v -> companionsTeslaPruneInterval = v
      );
      gate(
         builder.comment(
               "Walk the owner chain for the mod's friendly fire check without allocating. Companions asks whether two entities are linked before almost every hit, every projectile impact and every target pick, and the very first thing that check does twice is build a HashSet purely to guard against a loop while walking at most a projectile to its shooter to its owner. That set is allocated and thrown away for every candidate entity of every area of effect scan on every tick. The replacement walks the same chain with a plain loop and a depth limit of thirty two, which returns the same answer including the nothing at the end of a loop."
            )
            .define("fastOwnerWalk", true),
         v -> companionsFastOwnerWalk = v
      );
      builder.pop();
      builder.comment("All The Leaks patches.").push("alltheleaks");
      gate(
         builder.comment(
               "Drop dead entries from All The Leaks' leak tracker every five seconds instead of only when a world loads. The tracker keeps a weak reference to every chunk that unloads, on the client and the server, so it can report chunks that were never freed. Dead references were only cleared on world load, so at a high render distance the tracker collected hundreds of thousands of them while you travelled, every one of them hashes to the same bucket once its chunk is gone, and adding the next one could take over a hundred milliseconds in the middle of a frame. Pruning runs on a background thread, and leak reports still list every object that is really still alive."
            )
            .define("pruneDeadReferences", true),
         v -> alltheleaksPruneDeadReferences = v
      );
      gate(
         builder.comment(
               "Only rebuild All The Leaks' leak summary every five seconds while its debug screen summary is turned on, and right before it writes the summary to the log. The rebuild walks every tracked object and groups them by class on the client tick and on the server tick, and its result is only ever read by that debug screen line and the periodic log. The log and the force_refresh command still get an up to date summary."
            )
            .define("lazyLeakSummary", true),
         v -> alltheleaksLazyLeakSummary = v
      );
      builder.pop();
      builder.comment("Starcatcher patches.").push("starcatcher");
      gate(
         builder.comment(
               "Do not let a missing player profile take the server down when a tournament ends. The tournament tick runs once a second, and when a tournament runs out of time it looks the winner up in the server's game profile cache and calls get on the Optional without checking whether anything came back, so a winner whose entry is not in the cache, an offline player whose cache entry has expired, a score added by command or a usercache that was deleted between the tournament starting and finishing throws out of the server tick and kills the server. With this on the announcement falls back to the same question marks placeholder the mod already uses when it has no winner uuid at all, and everything else about the tournament ending is unchanged."
            )
            .define("tournamentProfileFallback", true),
         v -> starcatcherTournamentProfileFallback = v
      );
      builder.pop();
      builder.comment("NeoBackports patches.").push("neobackports");
      gate(
         builder.comment(
               "Stop rebuilding the whole default data component table on every data component question. Every has, get and getOrDefault on an item stack asks NeoBackports for the map of registered defaults, and that getter hands back a fresh ImmutableMap copy of the backing map every time instead of the map itself. Starcatcher asks whether a stack is a golden fish at the head of the vanilla item render type lookup, which is once per item drawn per frame, so a single open inventory or JEI page is thousands of those copies a second, and every mod that ships this library pays the same on every component read. With this on the copy is built once and reused until the backing map gains an item, which is the only way it can ever change, and the returned map is still immutable so nothing can write through it."
            )
            .define("cacheComponentDefaults", true),
         v -> neobackportsCacheComponentDefaults = v
      );
      builder.pop();
      builder.comment("Entity Texture Features patches.").push("etf");
      gate(
         builder.comment(
               "Stop the missing property error from copying a call stack. When a texture or model rule file leaves out a property, Entity Texture Features builds that property by reading it from the file and throwing its own error if the key is not there, and the code that asked catches it, discards it and moves on, which happens for every property type of every rule in every file. A big pack throws over ten thousand of those at launch and each one copies the loading thread's call stack, which nothing ever reads, because the only thing the mod does with the error is log its message. With this on the same error with the same message is thrown without capturing a stack. Client."
            )
            .define("stacklessPropertyExceptions", true),
         v -> etfStacklessPropertyExceptions = v
      );
      gate(
         builder.comment(
               "Remember which mob textures Entity Texture Features has looked at and prepare them again at the title screen on the next launch, a couple of milliseconds per tick, instead of the first time each mob comes into view. Preparing a texture looks up its random, emissive, blinking and enchanted variants in every resource pack, which froze the game for 20 to 60 ms when walking into a village or a fight full of mob types not seen yet this session. The list is config/collections_of_optimizations/warm-etf.txt. Client."
            )
            .define("warmTextures", true),
         v -> etfWarmTextures = v
      );
      gate(
         builder.comment(
               "Remember the texture Entity Texture Features made for each mob texture and hand the same one back. Its own cache missed for some textures every time a buffer was opened for them, so in a fight it built new texture records every frame, each one checking for variants again. Cleared with the mod's own reset on a resource reload. Client."
            )
            .define("textureMemo", true),
         v -> etfTextureMemo = v
      );
      builder.pop();
      builder.comment("Blessfulled patches.").push("blessfulled");
      gate(
         builder.comment(
               "Stop the GeckoLib hurt overlay layer re-rendering every animated entity a second time forever. Blessfulled adds a render layer to every GeckoLib entity renderer that draws the whole model again in white as the hurt flash, and it decides whether to draw by handing the entity's last damage source to a check that was written for the vanilla renderer path, which null checks that source before it asks. The GeckoLib layer does not, and on the default Hurt Overlay Condition the check reads \"anything that is not disabled is allowed\", so a null source, which is what every entity that has not been hit in the last two seconds has, is read as yes. The result is that every GeckoLib entity on screen pays a full second pass over its baked model, every bone and every quad rebuilt into a second buffer, on every single frame, forever, at an alpha of zero so nothing is ever visible from it. On the Only By Player setting the same missing null check calls getEntity on that null source instead and takes the client down from the render thread. With this on a missing damage source answers no, which is what the vanilla path already did and what the mod plainly meant, so the layer only runs in the window it was written for and the crash on Only By Player is gone. Turn it off for stock behaviour."
            )
            .define("fixGeckolibHurtOverlay", true),
         v -> blessfulledFixGeckolibHurtOverlay = v
      );
      gate(
         builder.comment(
               "Do not draw the hurt overlay while it is fully transparent. Both overlay paths, the vanilla renderer one and the GeckoLib layer one, fade the white flash out with the entity's hurtTime divided by ten, and hurtTime runs for ten ticks after a hit while the last damage source they gate on stays alive for forty, so for thirty ticks after every single hit the entity gets a complete extra model render at an alpha of zero, which the cutout render type discards pixel for pixel anyway. In a fight that is three quarters of a second of doubled geometry per mob per frame producing nothing. With this on the overlay is skipped whenever hurtTime has run out, which draws exactly the same picture, and the ten ticks that are actually visible are untouched. Turn it off for stock behaviour."
            )
            .define("skipInvisibleHurtOverlay", true),
         v -> blessfulledSkipInvisibleHurtOverlay = v
      );
      gate(
         builder.comment(
               "Skip the swing sound helper on swings that could never play one. The helper is called from both the hit and the miss branch of the vanilla attack handler and the first thing it does, before it looks at the side, the config toggle, the charge or the item, is read the held item and build a fresh ten element list of the eight swing sound registry entries. One of the things it then checks is whether the swing was strong enough, and when it was not the method does nothing at all. With this on a weak swing returns straight away, which is the same nothing the mod already did, without the list. Tiny, but it is free. Turn it off for stock behaviour."
            )
            .define("skipIdleSwingSound", true),
         v -> blessfulledSkipIdleSwingSound = v
      );
      gate(
         builder.comment(
               "Draw every damage popup on screen in one go instead of one popup at a time. Each popup, at the end of drawing itself, tells the shared buffer that every entity, block entity and particle in the world draws into to empty itself onto the GPU right now, every layer of it, so with twenty popups up after a sweep the whole buffer is walked, uploaded and drawn twenty times a frame instead of once. With this on the popups write their text into the buffer as before and the buffer is emptied once, right after the last particle of that kind has been drawn and while the camera is still set up for particles, so every popup lands in the same place, at the same size and in the same colour, in a single draw. Turn it off for stock behaviour."
            )
            .define("batchPopupFlush", true),
         v -> blessfulledBatchPopupFlush = v
      );
      builder.pop();
      builder.comment("Jaden's Nether Expansion patches.").push("netherexp");
      gate(
         builder.comment(
               "Work out which effect an antidote holds once per effect id instead of rebuilding and re-looking it up every single time anything asks. An antidote's colour is supplied by a tint handler, and a tint handler is asked for its answer once per tint layer per item per frame, for every antidote the game is currently drawing: the one in your hand, every one in an open inventory or chest, and every one on the page when the recipe viewer is showing them, which is easily a few hundred calls in a single frame. Each of those calls asks the stack for its tag with the create-if-absent method, which permanently attaches an empty compound to any antidote that did not already have one, and does it from the render thread. It then calls the effect lookup, which asks for the tag a second time, reads the stored effect id back out as text, builds a fresh resource location out of that text, which validates every character of the namespace and the path, and finally runs a registry lookup with it. None of that can produce a different answer between one frame and the next, because the stored id does not change while the item is sitting there and the effect registry is fixed once the game has loaded. With this on the text-to-effect step is remembered, capped at two hundred and fifty six distinct ids so a hand-crafted tag cannot grow it without bound, the tag is read without creating one, and the colour comes out of the remembered effect. The colour you see, the tooltip you see and the effect you get from drinking one are all unchanged. It also stops an antidote whose stored effect id is malformed or points at an effect that is not installed from throwing inside the renderer or inside the drink handler, which is what the stock code does; such an antidote now simply falls back to the default colour and no effect, the same as one with no effect set. Turn it off for stock behaviour."
            )
            .define("cacheAntidoteEffect", true),
         v -> netherexpCacheAntidoteEffect = v
      );
      gate(
         builder.comment(
               "Stop the sanctum compass doing inventory work on the client and on compasses that are switched off. The compass runs its inventory tick for every copy of it in every inventory on both sides, twenty times a second, and the very first thing it does, before it looks at the side it is on and before it looks at whether the compass is even active, is ask the stack for its tag with the create-if-absent method. On a compass that has never been activated that attaches an empty compound to it and leaves it there, which makes the client's copy of the stack differ from the server's and stops it lining up with a freshly crafted one for stacking and recipe matching purposes. Everything the method goes on to do is already fenced behind a server-side check and an is-active check, so on the client, and on any compass that is not currently counting down, the tag attachment is the only thing that happens at all. With this on the tick is skipped outright in exactly those two cases and the tag is left alone. An active compass on the server ticks exactly as before. Turn it off for stock behaviour."
            )
            .define("leanSanctumCompassTick", true),
         v -> netherexpLeanSanctumCompassTick = v
      );
      gate(
         builder.comment(
               "Stop the sanctum compass writing to the stack while its tooltip is being drawn. Building the tooltip asks the stack for its tag with the create-if-absent method, which means hovering over a compass that has never been activated quietly attaches an empty compound to the copy the client is holding, from the render thread, on every frame the tooltip is up. The two things the tooltip reads out of that tag, whether a structure is being tracked and whether the compass is active, are both absent on a compass with no tag, so the lines that get added are always the same three: the blank line, the how-to-activate line and the wraithing flesh line. With this on those exact three lines are added directly when the stack has no tag and nothing is written to the stack. A compass that does have a tag takes the stock path unchanged. Turn it off for stock behaviour."
            )
            .define("leanSanctumCompassTooltip", true),
         v -> netherexpLeanSanctumCompassTooltip = v
      );
      gate(
         builder.comment(
               "Find the players around a lit treacherous candle by walking the player list instead of sweeping the world. A lit candle asks, on every single tick, for every player inside a thirty three block cube centred on it, and it asks by way of the general entity search, which allocates a box and then walks every entity section that box touches, roughly four by three by four of them, testing everything it finds. It does that to end up with a list that can only ever contain players, and the level already keeps a list of exactly the players in it, which in single player is one entry and on a normal server is a handful. With this on that list is walked directly and each player is kept if it is a real server player, is not a spectator and its hitbox meets the same box, which are precisely the three tests the entity search was applying. The players that come back, and therefore who gets the boss bar and who gets the betrayed effect, are identical. A candle that is not lit never did this search and still does not. Turn it off for stock behaviour."
            )
            .define("leanCandlePlayerScan", true),
         v -> netherexpLeanCandlePlayerScan = v
      );
      gate(
         builder.comment(
               "Stop a lit treacherous candle resending the betrayed effect to everyone nearby on every tick. While the candle is lit it hands every player in range a two hundred tick betrayed effect once per tick. Handing out an effect that is already there with the same strength but a longer remaining time counts as a change, so the server refreshes the stored effect and sends that player an effect update packet, and because the effect is re-given every tick while it can only ever have ticked down by one, that happens twenty times a second per player for as long as the fight lasts. Nothing reads the remaining time, only whether the effect is there at all, which the red fog and the red screen shader both do. With this on the effect is only re-given once its remaining time has dropped below half of what it is being set to, so it still never runs out while a player is stood near a lit candle and the packet goes out roughly once every five seconds instead of twenty times a second. A player who does not have the effect yet, or has a weaker one, still gets it immediately. Turn it off for stock behaviour."
            )
            .define("throttleCandleEffectRefresh", true),
         v -> netherexpThrottleCandleEffectRefresh = v
      );
      builder.pop();
      builder.comment("Sophisticated Backpacks patches.").push("sophisticatedbackpacks");
      gate(
         builder.comment(
               "Work out each backpack block's outline shape the first time it is needed instead of all of them on the main thread at every resource reload."
            )
            .define("lazyShapes", true),
         v -> sophisticatedbackpacksLazyShapes = v
      );
      gate(
         builder.comment(
               "Let Sophisticated Backpacks leave alone every mob that is not carrying one of its backpacks. The mod listens to the living tick event, which fires for every living entity on the server every single tick, and the first thing it does there is ask the entity for its Forge persistent data and then pull the sophisticatedbackpacks compound out of it, twice. Asking for the persistent data creates and permanently attaches an empty compound to any entity that did not already have one, and that empty compound is then written into the save file as a ForgeData tag for the rest of that entity's life, while pulling out a compound that is not there hands back a freshly allocated one that is thrown away immediately. A world with a few hundred mobs loaded is paying a couple of thousand throwaway compound tags a second and is quietly growing the saved data of everything that has ever ticked, all to find out that the mob has no backpack. This reads the persistent data field directly without creating it, and if the mob has no sophisticatedbackpacks compound then neither branch of the handler could have done anything, so the handler is skipped outright. The same check is put in front of the chunk unload path that clears a dropped backpack's contents id, which reads the same data the same way for every monster that leaves the level. Mobs that actually spawned wearing a backpack take exactly the stock path, so mob backpack spawning, the jukebox upgrade they can carry and the contents cleanup all behave as before. Turn it off for stock behaviour."
            )
            .define("skipEntityDataChecks", true),
         v -> sophisticatedbackpacksSkipEntityDataChecks = v
      );
      builder.pop();
      builder.comment("Lionfish API patches.").push("lionfishapi");
      gate(
         builder.comment(
               "Make the fluid walking check that Lionfish API bolts onto every living thing's movement cheaper, with the exact same result. The library hooks into the movement code of every living entity in the game, on both the server and your client, and every time one of them moves while not going up it looks at twelve spots around its feet for fluid, allocating a fresh table of twelve offsets and twelve block positions to do it, purely so that a mod can say this entity may stand on this fluid. In practice only the Ignitium boots from L_Ender's Cataclysm use it, to walk on lava, but every cow, zombie and villager pays for it every tick. Those twelve spots are really only six different blocks, because half of the offsets round down onto a block that was already checked, and a repeat can never change the answer since the check only takes a strictly higher value. With this on the six real blocks are read once each in the same order, with no allocation at all when there is no fluid next to the entity, which is nearly always, and the whole thing is skipped outright if nothing is listening for the stand on fluid event. When fluid is found the exact same shape test is used, the same event is fired and the same result is applied. Turn it off for stock behaviour."
            )
            .define("leanFluidCollision", true),
         v -> lionfishapiLeanFluidCollision = v
      );
      gate(
         builder.comment(
               "Stop Lionfish API firing an event every time the game asks which render layer a fluid block belongs in, when nothing is listening for it. The library hooks the lookup the chunk builder makes for every single water and lava block while it builds the meshes of a chunk, creates a new event object and sends it through the whole Forge event bus, so that a mod could swap the layer. Cataclysm itself does not listen for it, and when nothing does every one of those events is thrown away and the layer that comes back is always the normal one. With this on the event is only built and sent when at least one listener is actually registered for it, and it is checked live every time, so a mod that does listen gets it exactly as before. Client side only. Turn it off for stock behaviour."
            )
            .define("skipIdleFluidRenderEvent", true),
         v -> lionfishapiSkipIdleFluidRenderEvent = v
      );
      gate(
         builder.comment(
               "Remember which model part has which name instead of searching for it over and over. Models built on Lionfish API, which includes a good part of L_Ender's Cataclysm, play their keyframe animations by looking every animated bone up by name, every frame, for every one of those mobs on screen. The lookup builds a brand new list of every part of the model, streams through it and compares names until it finds a match, so a boss with eighty parts and forty animated bones does a few thousand string compares and forty throwaway lists per frame just to find parts that never change. The library even declares a field for caching this and then never uses it. With this on each model keeps its own small name to part table, filled the first time a name is asked for, and hands back the same part the search would have found, the first one with that name. Client side only. Turn it off for stock behaviour if an addon model ever swaps its parts out after it is built."
            )
            .define("cacheModelDescendants", true),
         v -> lionfishapiCacheModelDescendants = v
      );
      gate(
         builder.comment(
               "Draw Lionfish API model boxes (L_Ender's Cataclysm bosses, mobs and 3D items) through Embeddium's bulk vertex writer, the same path the Citadel option uses. Stock creates a new vector for every face and every corner of every box and pushes each corner through the slow one vertex at a time path, every frame. With this on each box's corners are worked out once and then written in bulk with the same math, so the result is the same vertices. The only possible difference is that a corner landing exactly on zero may be written as plus zero instead of minus zero, which is the same point. Client. Turn it off for stock behaviour."
            )
            .define("fastModelRender", true),
         v -> lionfishapiFastModelRender = v
      );
      gate(
         builder.comment(
               "Reuse one rotation object when Lionfish API turns a model box, instead of creating up to three new ones per box per frame. The rotation is filled with exactly the same values, so boxes turn exactly the same. Client. Turn it off for stock behaviour."
            )
            .define("reuseBoxRotations", true),
         v -> lionfishapiReuseBoxRotations = v
      );
      gate(
         builder.comment(
               "Remember the list of parts of each Cataclysm model instead of building a new list every frame to reset the model's pose. Every Cataclysm model always lists the same fixed parts in the same order, so the reset is exactly the same. Models from other mods built on Lionfish API are left alone. Client. Turn it off for stock behaviour."
            )
            .define("cacheModelParts", true),
         v -> lionfishapiCacheModelParts = v
      );
      gate(
         builder.comment(
               "Make Lionfish API's attack animation steps reuse their bookkeeping. Every step of an attack animation copied one table of part movements into another and threw away and recreated a movement object for every animated part, every frame, for every boss mid attack. With this on the two tables are swapped instead of copied and the movement objects are cleared and reused, so each part moves by exactly the same amounts. Client. Turn it off for stock behaviour."
            )
            .define("leanModelAnimator", true),
         v -> lionfishapiLeanModelAnimator = v
      );
      gate(
         builder.comment(
               "Play Lionfish API keyframe animations (Coralssus, Wadjet and other newer Cataclysm models) with plain loops instead of building a pair of throwaway functions per animated bone per frame. Same keyframe search, same math, same order, so the animation is exactly the same. Client. Turn it off for stock behaviour."
            )
            .define("leanKeyframeAnimation", true),
         v -> lionfishapiLeanKeyframeAnimation = v
      );
      builder.pop();
      builder.comment("Chimes patches.").push("chimes");
      gate(
         builder.comment(
               "Stop wind chimes and wind bells looking for phantoms on the client. Every chime and bell ticks on both logical sides and each tick asks the level for every phantom in a box 51 blocks wide for chimes and 9 for bells, then clears their target and plays the phantom hurt sound. On the client the target clear does nothing because phantom targets are only decided by the server, and the sound call from a client level with no player attached plays nothing, so the whole scan is thrown away. With this on the client skips the scan and the server keeps doing it exactly as before. Nothing visible or audible changes. Turn it off for stock behaviour."
            )
            .define("skipClientPhantomScan", true),
         v -> chimesSkipClientPhantomScan = v
      );
      gate(
         builder.comment(
               "How often, in ticks, each wind chime and wind bell scans for phantoms on the server. Stock scans every tick, and a chime's box is 51 blocks wide, so it walks roughly 64 entity sections per chime per tick just to find the phantoms it should calm, which adds up fast with a porch full of chimes. Each chime keeps its own offset so they do not all scan on the same tick. A phantom that picks a target near a chime can keep it for up to this many ticks minus one before the chime clears it; a phantom takes seconds to line up a swoop so this is not noticeable at small values. 1 scans every tick like stock."
            )
            .defineInRange("phantomScanInterval", 4, 1, 40),
         1,
         v -> chimesPhantomScanInterval = v
      );
      builder.pop();
      builder.comment("AudioYT patches.").push("audioyt");
      gate(
         builder.comment(
               "Make AudioYT's jukebox watcher skip chunk sections that cannot hold a jukebox. Every 5 server ticks it reads every block in a 33 by 17 by 33 box around every player (18,513 getBlockState calls per player) to find jukeboxes, even when there is none anywhere near. With this on it reads the same blocks in the same order, but leaves out a whole 16 block run when the chunk section it lies in is all air or its palette has no jukebox in it, which is exactly the case where no block of it can be a jukebox. Every jukebox found is handled by the same code with the same arguments as before. Turn it off for stock behaviour."
            )
            .define("skipEmptyJukeboxSections", true),
         v -> audioytSkipEmptyJukeboxSections = v
      );
      builder.pop();
      builder.comment("Trials patches.").push("trials");
      gate(
         builder.comment(
               "Stop the Trials crafter searching the recipe list while its grid is empty. Every crafter, loaded and empty, asked the recipe manager for a crafting recipe on every tick, which tests every crafting recipe of the pack. The first empty-grid lookup after each datapack load is still made; when it finds nothing, empty crafters skip the lookup from then on and clear their result slot exactly as before. If any recipe ever matched an empty grid the lookup stays on. Turn it off for stock behaviour."
            )
            .define("skipEmptyCrafterLookup", true),
         v -> trialsSkipEmptyCrafterLookup = v
      );
      builder.pop();
      builder.comment("Farm and Charm patches.").push("farmandcharm");
      gate(
         builder.comment(
               "Make the Farm and Charm silo test whether a slot is empty before it looks up a drying recipe for it. The silo walks up to 81 slots every tick and for each one, empty or not, streams over every silo recipe, and only then throws the answer away for an empty slot. The lookup changes nothing, so leaving it out for empty slots gives the same result. Turn it off for stock behaviour."
            )
            .define("skipEmptySiloLookup", true),
         v -> farmandcharmSkipEmptySiloLookup = v
      );
      builder.pop();
      builder.comment("Library Ferret patches.").push("libraryferret");
      gate(
         builder.comment(
               "How often, in ticks, each unbreakable beacon (iron, gold, diamond, emerald, netherite) looks for players in its 50 block box. Stock looks every tick and gives each player a 5 tick curse effect again each time. At 4 the effect is renewed before it runs out, so a player in range never loses it; a player who walks into range gets it up to 3 ticks later. Each beacon keeps its own offset. 1 scans every tick like stock."
            )
            .defineInRange("beaconInterval", 4, 1, 4),
         1,
         v -> libraryferretBeaconInterval = v
      );
      builder.pop();
      builder.comment("Tom's Simple Storage patches.").push("tomsstorage");
      gate(
         builder.comment(
               "How often, in ticks, an open storage terminal rebuilds its item list from the connected inventory. Stock rebuilds it over every slot on every tick while any player has the terminal open, and the menu then compares the whole list with what the client has on every tick as well. With this on the list is rebuilt at most every few ticks and straight away on the next tick after the terminal pulled or pushed items itself; changes made by hoppers or other players show up at most this many ticks minus one later, and the menu only compares the list after it was rebuilt. 1 rebuilds every tick like stock."
            )
            .defineInRange("terminalRefreshInterval", 4, 1, 20),
         1,
         v -> tomsstorageTerminalRefreshInterval = v
      );
      builder.pop();
      builder.comment("Primal patches.").push("primal");
      gate(
         builder.comment(
               "How often, in ticks, each Dreamcatcher searches for monsters in its 16 by 10 by 16 box and scans the 7 by 7 by 7 blocks around it for a bed. Stock does both on every tick. The attack countdown and the phantom search every 40 ticks keep running every tick. The mob near and bed near states follow the world up to this many ticks minus one later. 1 searches every tick like stock."
            )
            .defineInRange("dreamcatcherScanInterval", 4, 1, 20),
         1,
         v -> primalDreamcatcherScanInterval = v
      );
      gate(
         builder.comment(
               "Stop the Primal conch shell list marking itself changed on every tick for every tamed pet. Each tick the mod writes every pet's position back into the list even when it is the same as before and flags the list to be saved again. With this on nothing is written when the position is unchanged, so the list holds the same data and is saved with it, but the save is no longer forced by a list that did not change. Turn it off for stock behaviour."
            )
            .define("skipUnchangedConchPet", true),
         v -> primalSkipUnchangedConchPet = v
      );
      builder.pop();
      builder.comment("Block Factory's Bosses patches.").push("blockfactorybosses");
      gate(
         builder.comment(
               "How often, in ticks, a boss spawner block looks for a boss within 16 blocks and for a player within 8. Stock does both on every tick of every loaded spawner. With this on a spawner reacts up to this many ticks minus one later, to a boss arriving (it removes itself) and to a player stepping close (it spawns the boss). Each spawner keeps its own offset. 1 checks every tick like stock."
            )
            .defineInRange("spawnerInterval", 4, 1, 20),
         1,
         v -> blockfactorybossesSpawnerInterval = v
      );
      builder.pop();
      builder.comment("No Structure Overlap patches.").push("nostructureoverlap");
      gate(
         builder.comment(
               "Index the structures No Structure Overlap remembers by area. Before a structure is generated the mod walks every structure ever placed since the world was opened (the list only grows) to see whether one lies within 160 blocks. With this on only the structures in the neighbouring 256 block cells are tested, with the same test, so the answer is the same. Turn it off for stock behaviour."
            )
            .define("indexPlacedStructures", true),
         v -> nostructureoverlapIndexPlaced = v
      );
      builder.pop();
      builder.comment("Render asset fixes, applied while the game bakes the block models of mods. Client. They take effect at the next resource reload (F3+T) or restart.").push("renderfix");
      gate(
         builder.comment(
               "Give a face a cullface when it lies exactly on the block boundary plane it points out of, inside the block, and has none. Without one the game cannot skip the face next to a solid neighbour (the bottom of a table leg on the ground, the back of a shelf on a wall); it is drawn and meshed for nothing. A face on the boundary pointing out can only be seen from the neighbouring block's cell, so with an opaque full neighbour the picture is the same. Faces of translucent models, mod models only (never minecraft or forge models), and faces that stick out of the block, point inward or are not exactly on the plane are left alone. The count of models and faces changed is logged once the models are loaded. Turn it off for stock behaviour."
            )
            .define("cullBoundaryFaces", true),
         v -> renderfixCullBoundaryFaces = v
      );
      gate(
         builder.comment(
               "Draw a model cutout_mipped instead of translucent when its render type says translucent but every texture one of its faces uses has only alpha 0 or 255 in every pixel and frame (checked on the PNG; interpolated animations stay as they are). Such a model never blends, so the translucent pass, its sorting and its alpha blending are paid for nothing. Mipmaps stay on because the translucent pass uses them; the only difference is that the soft edges of the small mip levels are cut at alpha 0.1 instead of blended. The count of models changed is logged once the models are loaded. Turn it off for stock behaviour."
            )
            .define("cutoutForBinaryAlpha", true),
         v -> renderfixCutoutBinaryAlpha = v
      );
      builder.pop();
   }

   public static void onLoad(Loading event) {
      bake();
   }

   public static void onReload(Reloading event) {
      bake();
   }

   /** hands every setting's current value to the code that reads it */
   public static void bake() {
      if (SPEC.isLoaded()) {
         for (Runnable baker : BAKERS) {
            baker.run();
         }
      }
   }

   static {
      Builder builder = new Builder();
      define(builder);
      SPEC = builder.build();
   }

   @FunctionalInterface
   private interface BoolSink {
      void accept(boolean var1);
   }
}
