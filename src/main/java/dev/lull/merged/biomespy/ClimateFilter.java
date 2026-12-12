package dev.lull.merged.biomespy;

import com.mojang.datafixers.util.Pair;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The climate ranges in which the wanted biomes are listed. A column whose temperature, humidity, continentalness,
 * erosion and weirdness lie outside them is not looked at further: the full biome (and structure) test costs far more.
 * After BiomeSpy (moepus, MIT). Where the ranges cannot be known - a wanted biome with no listed climate, or one placed
 * by its own rule (Alex's Caves) - there is no filter and the search is vanilla's.
 *
 * <p>The filter is not exact: a biome can win just outside its listed ranges, and a structure's own test point lies
 * some blocks from the points tried here.
 */
public final class ClimateFilter {
    private static final Logger LOG = LoggerFactory.getLogger("Sleepium biome search");
    /** a range this wide covers the whole climate: nothing to test */
    private static final long WHOLE = 20000L;
    /** the answer for a column that cannot hold a wanted biome: in no set of biomes */
    public static final Holder<Biome> NO_BIOME = Holder.direct(null);
    private static final ClimateFilter NONE = new ClimateFilter(null);
    private static final Map<Climate.ParameterList<Holder<Biome>>, Map<Object, ClimateFilter>> CACHE = new WeakHashMap<>();

    /** min and max of temperature, humidity, continentalness, erosion, weirdness */
    private final long[] range;

    private ClimateFilter(long[] range) {
        this.range = range;
    }

    public boolean filters() {
        return range != null;
    }

    /**
     * @param key what the filter is cached under (the set itself, or the structure)
     * @param wanted asked only when the filter is not cached yet
     */
    public static synchronized ClimateFilter of(Climate.ParameterList<Holder<Biome>> parameters, Object key,
                                               Supplier<? extends Collection<Holder<Biome>>> wanted, LevelReader level) {
        return CACHE.computeIfAbsent(parameters, p -> new java.util.HashMap<>())
                .computeIfAbsent(key, k -> build(parameters, Set.copyOf(wanted.get()), level));
    }

    private static ClimateFilter build(Climate.ParameterList<Holder<Biome>> parameters, Set<Holder<Biome>> wanted, LevelReader level) {
        if (wanted.isEmpty()) return NONE;
        for (Holder<Biome> biome : wanted) {
            if (biome.unwrapKey().map(k -> k.location().getNamespace().equals("alexscaves")).orElse(true)) return NONE;
        }
        long[] range = {Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE, Long.MIN_VALUE,
                Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE, Long.MIN_VALUE};
        Set<Holder<Biome>> listed = new java.util.HashSet<>();
        for (Pair<Climate.ParameterPoint, Holder<Biome>> pair : parameters.values()) {
            if (wanted.contains(pair.getSecond())) {
                listed.add(pair.getSecond());
                add(range, pair.getFirst());
            }
        }
        if (ModList.get().isLoaded("terrablender") && !addRegions(range, listed, wanted, level)) return NONE;
        if (listed.size() < wanted.size()) return NONE;   // a biome placed some other way
        return new ClimateFilter(range);
    }

    private static void add(long[] range, Climate.ParameterPoint point) {
        Climate.Parameter[] values = {point.temperature(), point.humidity(), point.continentalness(), point.erosion(), point.weirdness()};
        for (int i = 0; i < values.length; i++) {
            range[2 * i] = Math.min(range[2 * i], values[i].min());
            range[2 * i + 1] = Math.max(range[2 * i + 1], values[i].max());
        }
    }

    /** every TerraBlender region's biomes too (their lists are not in the dimension's own) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean addRegions(long[] range, Set<Holder<Biome>> listed, Set<Holder<Biome>> wanted, LevelReader level) {
        try {
            Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            Class<?> regions = Class.forName("terrablender.api.Regions");
            Class<?> type = Class.forName("terrablender.api.RegionType");
            Method get = regions.getMethod("get", type);
            Method add = null;
            for (Method m : Class.forName("terrablender.api.Region").getMethods())
                if (m.getName().equals("addBiomes") && m.getParameterCount() == 2) add = m;
            if (add == null) return false;
            for (Object t : type.getEnumConstants()) {
                for (Object region : (List<?>) get.invoke(null, t)) {
                    Consumer<Pair<Climate.ParameterPoint, net.minecraft.resources.ResourceKey<Biome>>> sink = pair ->
                            biomes.getHolder(pair.getSecond()).ifPresent(holder -> {
                                if (wanted.contains(holder)) {
                                    listed.add(holder);
                                    add(range, pair.getFirst());
                                }
                            });
                    add.invoke(region, biomes, sink);
                }
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("TerraBlender's regions could not be read: the search is not filtered", e);
            return false;
        }
    }

    /** whether the column at the block x, z has a climate the wanted biomes are listed in */
    public boolean fits(Climate.Sampler sampler, int x, int z) {
        if (range == null) return true;
        DensityFunction.SinglePointContext at = new DensityFunction.SinglePointContext(x, 0, z);
        return fits(0, sampler.temperature(), at) && fits(1, sampler.humidity(), at) && fits(4, sampler.weirdness(), at)
                && fits(2, sampler.continentalness(), at) && fits(3, sampler.erosion(), at);
    }

    private boolean fits(int i, DensityFunction noise, DensityFunction.FunctionContext at) {
        long min = range[2 * i], max = range[2 * i + 1];
        if (max - min >= WHOLE) return true;
        long value = Climate.quantizeCoord((float) noise.compute(at));
        return value >= min && value <= max;
    }

    /** the last column asked about in one biome search: the heights of a column share its climate */
    public static final class Column {
        public ClimateFilter filter;
        public int x, z;
        public boolean known, fits;
    }

}
