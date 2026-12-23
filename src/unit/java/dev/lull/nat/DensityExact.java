package dev.lull.nat;

import dev.lull.optsupport.NoiseOnce;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The compiled columns ({@link DensityColumn}) against vanilla's own fill of the same interpolators, on vanilla's noise
 * settings, both as vanilla builds the chunk and with NoiseOnce's cache marks (on in the game).
 */
final class DensityExact {
    private DensityExact() {}

    static void check(SplittableRandom r, BiConsumer<String, double[][]> compare, java.util.function.Consumer<String> fail)
            throws ReflectiveOperationException {
        check(r, VanillaRegistries.createLookup(), "", compare, fail);
        // world generation datapacks of the played pack, read from the mod jars: -Pexact.datapack="a.jar;b.jar" applies
        // the jars in that order (the last one wins a path), "|" starts another case, e.g.
        // "larion.jar;Terralith.jar|Terralith.jar;larion.jar|Nullscape.jar"
        String datapacks = System.getProperty("exact.datapack");
        if (datapacks == null) return;
        registerLarion();
        for (String one : datapacks.split("\\|")) {
            List<File> files = Arrays.stream(one.split(";")).filter(name -> !name.isBlank()).map(File::new).toList();
            String label = String.join(" < ", files.stream().map(File::getName).toList());
            check(r, datapack(files), "datapack " + label + " ", compare, fail);
        }
    }

    /**
     * -Pexact.allowReject=a,b : a case may leave interpolators uncompiled whose reason starts with one of these (or
     * everything with *); without it a rejection fails the run.
     */
    private static boolean allowed(String reason) {
        String list = System.getProperty("exact.allowReject", "");
        for (String prefix : list.split(",")) {
            if (prefix.equals("*") || (!prefix.isBlank() && reason.startsWith(prefix.trim()))) return true;
        }
        return false;
    }

    private static HolderLookup.Provider datapack(List<File> files) {
        List<net.minecraft.server.packs.PackResources> packs = new ArrayList<>();
        packs.add(new FilePackResources("vanilla", new File("build/moddev/artifacts/client-extra-1.20.1-47.4.9.jar"), true));
        for (File file : files) packs.add(new FilePackResources(file.getName(), file, false));
        var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs);
        return RegistryDataLoader.load(resources, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),
                RegistryDataLoader.WORLDGEN_REGISTRIES);
    }

    /**
     * Larion Forge Port's density function types and its surface condition under the same names and class names as in
     * its jar (src/unit/java/com/misanthropy/...: the jar's own classes use Forge and SRG names and cannot load here).
     * The registries are frozen after the bootstrap: open for this one call.
     */
    private static void registerLarion() throws ReflectiveOperationException {
        Registry<?> types = BuiltInRegistries.DENSITY_FUNCTION_TYPE;
        Registry<?> conditions = BuiltInRegistries.MATERIAL_CONDITION;
        Field frozen = types.getClass().getDeclaredField("frozen");
        frozen.setAccessible(true);
        boolean typesFrozen = frozen.getBoolean(types), conditionsFrozen = frozen.getBoolean(conditions);
        frozen.setBoolean(types, false);
        frozen.setBoolean(conditions, false);
        try {
            String ns = "larionforgeport";
            var t = BuiltInRegistries.DENSITY_FUNCTION_TYPE;
            Registry.register(t, new ResourceLocation(ns, "div"), com.misanthropy.linggango.larionforgeport.density_function_types.Division.CODEC.codec());
            Registry.register(t, new ResourceLocation(ns, "sqrt"), com.misanthropy.linggango.larionforgeport.density_function_types.Sqrt.CODEC.codec());
            Registry.register(t, new ResourceLocation(ns, "signum"), com.misanthropy.linggango.larionforgeport.density_function_types.Signum.CODEC.codec());
            Registry.register(t, new ResourceLocation(ns, "sine"), com.misanthropy.linggango.larionforgeport.density_function_types.Sine.CODEC.codec());
            Registry.register(t, new ResourceLocation(ns, "x"), com.misanthropy.linggango.larionforgeport.density_function_types.XCoord.CODEC.codec());
            Registry.register(t, new ResourceLocation(ns, "z"), com.misanthropy.linggango.larionforgeport.density_function_types.ZCoord.CODEC.codec());
            Registry.register(BuiltInRegistries.MATERIAL_CONDITION, new ResourceLocation(ns, "somewhat_steep"),
                    com.misanthropy.linggango.larionforgeport.SomewhatSteepMaterialCondition.CODEC.codec());
        } finally {
            frozen.setBoolean(types, typesFrozen);
            frozen.setBoolean(conditions, conditionsFrozen);
        }
    }

    private static void check(SplittableRandom r, HolderLookup.Provider lookup, String source,
            BiConsumer<String, double[][]> compare, java.util.function.Consumer<String> fail)
            throws ReflectiveOperationException {
        DensityColumn.Programs programs = programs();
        for (ResourceKey<NoiseGeneratorSettings> key : List.of(NoiseGeneratorSettings.OVERWORLD,
                NoiseGeneratorSettings.LARGE_BIOMES, NoiseGeneratorSettings.AMPLIFIED, NoiseGeneratorSettings.NETHER,
                NoiseGeneratorSettings.END, NoiseGeneratorSettings.CAVES, NoiseGeneratorSettings.FLOATING_ISLANDS)) {
            NoiseGeneratorSettings settings = lookup.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key).value();
            for (boolean once : new boolean[] {false, true}) {
                RandomState random = RandomState.create(lookup.asGetterLookup(), key, r.nextLong());
                if (once) set(random, "router", NoiseOnce.router((NoiseRouter) get(random, "router")));
                String what = source + key.location().getPath() + (once ? " with marks" : "");
                int interpolators = 0, compiled = 0;
                Map<String, Integer> reasons = new TreeMap<>();
                List<String> first = new ArrayList<>();
                for (int chunk = 0; chunk < 6; chunk++) {
                    int chunkX = chunk == 0 ? 0 : r.nextInt(-200_000, 200_000);
                    int chunkZ = chunk == 0 ? 0 : r.nextInt(-200_000, 200_000);
                    List<String> notes = new ArrayList<>();
                    int[] counts = chunk(random, settings, chunkX, chunkZ, programs, compare, what, reasons, notes);
                    if (chunk == 0) first = notes;
                    interpolators += counts[0];
                    compiled += counts[1];
                }
                System.out.println("density " + what + ": " + compiled + " of " + interpolators + " interpolators compiled");
                first.forEach(note -> System.out.println("    chunk 0, " + note));
                for (Map.Entry<String, Integer> reason : reasons.entrySet()) {
                    System.out.println("    rejected x" + reason.getValue() + ": " + reason.getKey());
                    if (!allowed(reason.getKey())) fail.accept(what + ": " + reason.getValue() + " interpolators not compiled: " + reason.getKey());
                }
            }
        }
    }

    private static int[] chunk(RandomState random, NoiseGeneratorSettings settings, int chunkX, int chunkZ,
            DensityColumn.Programs programs, BiConsumer<String, double[][]> compare, String what,
            Map<String, Integer> reasons, List<String> notes) throws ReflectiveOperationException {
        NoiseSettings noise = settings.noiseSettings();
        int cells = 16 / noise.getCellWidth();
        Class<?> marker = Class.forName("net.minecraft.world.level.levelgen.DensityFunctions$BeardifierMarker");
        Aquifer.FluidStatus sea = new Aquifer.FluidStatus(settings.seaLevel(), Blocks.WATER.defaultBlockState());
        NoiseChunk chunk = new NoiseChunk(cells, random, chunkX << 4, chunkZ << 4, noise,
                (DensityFunctions.BeardifierOrMarker) marker.getEnumConstants()[0], settings, (x, y, z) -> sea, Blender.empty());
        List<?> interpolators = (List<?>) get(chunk, "interpolators");
        DensityFunction.ContextProvider provider = (DensityFunction.ContextProvider) get(chunk, "sliceFillingContextProvider");
        chunk.initializeForFirstCellX();
        Map<Object, DensityColumn> columns = new IdentityHashMap<>();
        int index = 0;
        for (Object interpolator : interpolators) {
            String[] why = new String[1];
            DensityColumn column = DensityColumn.compile((DensityFunction) get(interpolator, "noiseFiller"), true, programs,
                    type -> false, reason -> why[0] = reason);
            if (column != null) {
                columns.put(interpolator, column);
                if (index == 0) notes.add("interpolator 0 compiled: " + column.describe());
            } else {
                reasons.merge(why[0], 1, Integer::sum);
                notes.add("interpolator " + index + ": NOT compiled, " + why[0]);
            }
            index++;
        }
        int cellWidth = noise.getCellWidth();
        int firstCellZ = (int) get(chunk, "firstCellZ");
        for (int i = 0; i <= cells; i++) {
            set(chunk, "cellStartBlockZ", (firstCellZ + i) * cellWidth);
            set(chunk, "arrayInterpolationCounter", (long) get(chunk, "arrayInterpolationCounter") + 1);
            int n = 0;
            for (Object interpolator : interpolators) {
                double[] expected = ((double[][]) get(interpolator, "slice0"))[i];
                DensityColumn column = columns.get(interpolator);
                if (column != null) {
                    double[] actual = new double[expected.length];
                    column.fill(actual, provider);
                    compare.accept("density " + what + " chunk " + chunkX + " " + chunkZ + " column " + i + " interpolator " + n,
                            new double[][] {expected, actual});
                }
                n++;
            }
        }
        return new int[] {interpolators.size(), columns.size()};
    }

    private static DensityColumn.Programs programs() {
        Map<Object, ByteBuffer> known = new IdentityHashMap<>();
        return new DensityColumn.Programs() {
            @Override
            public ByteBuffer normal(NormalNoise noise) {
                return known.computeIfAbsent(noise, n -> NativeExactness.programNormal(noise));
            }

            @Override
            public ByteBuffer blended(BlendedNoise noise) {
                return known.computeIfAbsent(noise, n -> NativeExactness.programBlended(noise));
            }

            /** the stand-ins of src/unit stand for the jar's classes: the hash check is made against the real jar by LarionExact */
            @Override
            public boolean larion(Class<?> type) {
                return LarionOps.kind(type) != null;
            }
        };
    }

    private static Field field(Object owner, String name) throws NoSuchFieldException {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Object get(Object owner, String name) throws ReflectiveOperationException {
        return field(owner, name).get(owner);
    }

    private static void set(Object owner, String name, Object value) throws ReflectiveOperationException {
        field(owner, name).set(owner, value);
    }
}
