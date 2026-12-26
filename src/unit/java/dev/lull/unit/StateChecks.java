package dev.lull.unit;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Table;
import dev.lull.merged.ferritecore.ModelCaches;
import dev.lull.merged.ferritecore.ModelSides;
import dev.lull.merged.ferritecore.StateMaps;
import dev.lull.merged.ferritecore.ShapeDedup;
import dev.lull.merged.ferritecore.NeighborTables;
import dev.lull.merged.ferritecore.Shared;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.SliceShape;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The FerriteCore-class memory mechanisms (dev.lull.merged.ferritecore) against the rules of the originals. */
public final class StateChecks {
    private StateChecks() {}

    public static void run() {
        neighbours();
        collector();
        sharedData();
        modelCaches();
        shapes();
        quads();
        propertyViews();
        modelSides();
    }

    /** the first blocks of a property set get value views, which must read exactly as the maps they stand for */
    private static void propertyViews() {
        String lit = new String("lit");
        String age = new String("age");
        Map<String, List<Object>> possible = Map.of(lit, List.of(true, false), age, List.of(0, 1, 2));
        for (int block = 0; block < 5; block++) {
            Map<Map<String, Object>, String> states = new LinkedHashMap<>();
            for (Object on : possible.get(lit))
                for (Object years : possible.get(age))
                    states.put(ImmutableMap.of(lit, on, age, years), block + "/" + on + "/" + years);
            for (Map.Entry<Map<String, Object>, String> state : states.entrySet()) {
                ImmutableMap<String, Object> own = (ImmutableMap<String, Object>) state.getKey();
                ImmutableMap<String, Object> kept = StateMaps.compact(own, NeighborTables.tableFor(states, own, possible::get));
                check(kept.getClass().getSimpleName().equals("SleepiumStateMap") == block < 3, "views for the first blocks: " + block);
                check(kept.equals(own) && own.equals(kept) && kept.hashCode() == own.hashCode(), "equal to its map");
                same(own.toString(), kept.toString(), "printed");
                check(new ArrayList<>(kept.entrySet()).equals(new ArrayList<>(own.entrySet())), "entry order");
                check(new ArrayList<>(kept.keySet()).equals(new ArrayList<>(own.keySet())), "key order");
                check(new ArrayList<>(kept.values()).equals(new ArrayList<>(own.values())), "value order");
                check(kept.size() == 2 && !kept.isEmpty() && kept.containsKey(lit) && !kept.containsKey("none"), "size and keys");
                check(kept.get(lit) == own.get(lit) && kept.get(new String("age")) == own.get(age), "the same value objects");
                check(kept.get("none") == null && kept.get(null) == null, "no such property");
                check(kept.containsValue(own.get(age)) && ImmutableMap.copyOf(kept) == kept, "guava reads it as immutable");
            }
        }
        // one property: a shared one-entry map
        Map<Map<String, Object>, String> single = new LinkedHashMap<>();
        single.put(ImmutableMap.of(age, 0), "a");
        single.put(ImmutableMap.of(age, 1), "b");
        single.put(ImmutableMap.of(age, 2), "c");
        ImmutableMap<String, Object> own = ImmutableMap.of(age, 0);
        check(StateMaps.compact(own, NeighborTables.tableFor(single, own, possible::get)) == Shared.map(ImmutableMap.<String, Object>of(age, 0)), "one property");
    }

    private static void modelSides() {
        List<net.minecraft.client.renderer.block.model.BakedQuad> empty = ModelSides.unculled(new ArrayList<>());
        check((Object) empty == List.of(), "one empty list");
        EnumMap<Direction, List<net.minecraft.client.renderer.block.model.BakedQuad>> none = new EnumMap<>(Direction.class);
        EnumMap<Direction, List<net.minecraft.client.renderer.block.model.BakedQuad>> other = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            none.put(side, new ArrayList<>());
            other.put(side, new ArrayList<>());
        }
        var first = ModelSides.culled(none);
        check(first == ModelSides.culled(other) && first.size() == 6, "one empty side map");
        check(ModelSides.culled(first) == first, "done once, not again");
        var lazy = new java.util.LinkedList<net.minecraft.client.renderer.block.model.BakedQuad>();
        check(ModelSides.unculled(lazy) == lazy, "another list class stays");
        check(ModelSides.culled(new java.util.HashMap<>()).isEmpty(), "another map class stays");

        VoxelShape[] full = faces(Shapes.block());
        check(ShapeDedup.occlusion(full) == ShapeDedup.occlusion(faces(Shapes.block())), "one array of full faces");
    }

    /** a block with "lit" (true, false) and "age" (0, 1, 2): six states, vanilla's table rebuilt as the oracle */
    private static void neighbours() {
        Map<String, List<Object>> possible = Map.of("lit", List.of(true, false), "age", List.of(0, 1, 2));
        Map<Map<String, Object>, String> states = new LinkedHashMap<>();
        for (Object lit : possible.get("lit"))
            for (Object age : possible.get("age"))
                states.put(ImmutableMap.of("lit", lit, "age", age), lit + "/" + age);
        for (Map.Entry<Map<String, Object>, String> state : states.entrySet()) {
            Map<String, Object> values = state.getKey();
            Table<String, Object, String> table = NeighborTables.tableFor(states, values, possible::get);
            // StateHolder.populateNeighbours: every other value of every property, the rest unchanged
            Table<String, Object, String> vanilla = HashBasedTable.create();
            for (Map.Entry<String, Object> own : values.entrySet())
                for (Object other : possible.get(own.getKey()))
                    if (!other.equals(own.getValue())) {
                        Map<String, Object> changed = new LinkedHashMap<>(values);
                        changed.put(own.getKey(), other);
                        vanilla.put(own.getKey(), other, states.get(changed));
                    }
            for (String property : List.of("lit", "age", "absent"))
                for (Object value : List.of(true, false, 0, 1, 2, 7, "true"))
                    same(vanilla.get(property, value), table.get(property, value), state.getValue() + " " + property + "=" + value);
            check(table.cellSet().equals(vanilla.cellSet()), "every cell for a direct reader of " + state.getValue());
        }
        // by hand: from lit=true, age=1
        Table<String, Object, String> table = NeighborTables.tableFor(states, ImmutableMap.of("lit", true, "age", 1), possible::get);
        same("false/1", table.get("lit", false), "lit off");
        same("true/2", table.get("age", 2), "age up");
        same("true/2", table.get(new String("age"), 2), "an equal property");
        // a property order of the state's own map other than the block's first one
        Table<String, Object, String> reordered = NeighborTables.tableFor(states, ImmutableMap.of("age", 2, "lit", false), possible::get);
        same("true/2", reordered.get("lit", true), "order of the map does not matter");
        // not every combination is there: vanilla's table stays
        Map<Map<String, Object>, String> partial = new LinkedHashMap<>();
        partial.put(ImmutableMap.of("lit", true, "age", 0), "a");
        partial.put(ImmutableMap.of("lit", false, "age", 0), "b");
        check(NeighborTables.tableFor(partial, ImmutableMap.of("lit", true, "age", 0), possible::get) == null, "partial states");
        check(NeighborTables.tableFor(partial, ImmutableMap.of("lit", false, "age", 0), possible::get) == null, "partial states, second");
    }

    private static void sharedData() {
        String north = "north";
        String south = "south";
        Boolean yes = true;
        ImmutableMap<String, Boolean> first = Shared.map(ImmutableMap.of(north, yes, south, yes));
        check(Shared.map(ImmutableMap.of(north, yes, south, yes)) == first, "same keys, values and order: one map");
        ImmutableMap<String, Boolean> reordered = ImmutableMap.of(south, yes, north, yes);
        check(Shared.map(reordered) == reordered, "another order keeps its own iteration order");
        ImmutableMap<String, Boolean> equalKeys = ImmutableMap.of(new String("north"), yes, south, yes);
        check(Shared.map(equalKeys) == equalKeys, "equal but other key objects stay apart");

        boolean[] flags = Shared.flags(new boolean[] {true, false, true});
        check(Shared.flags(new boolean[] {true, false, true}) == flags, "equal flags: one array");
        check(Shared.flags(new boolean[] {true, true, true}) != flags, "other flags: another array");
    }

    private static void modelCaches() {
        Predicate<Integer> outside = n -> true;
        check(ModelCaches.allOf(List.of(outside)) != ModelCaches.allOf(List.of(outside)), "before the first reload nothing is kept");
        Object lone = new String("north");
        ModelCaches.condition(lone, "v", outside);
        Predicate<Integer> other = n -> false;
        check(ModelCaches.condition(lone, "v", other) == other, "nor a condition");
        check(ModelCaches.model(List.of(outside), p -> new Object()) != ModelCaches.model(List.of(outside), p -> new Object()), "nor a model");
        ModelCaches.begin();
        Predicate<Integer> even = n -> n % 2 == 0;
        Predicate<Integer> small = n -> n < 10;
        Predicate<Integer> both = ModelCaches.allOf(List.of(even, small));
        Predicate<Integer> either = ModelCaches.anyOf(List.of(even, small));
        check(both.test(4) && !both.test(5) && !both.test(12), "all of");
        check(either.test(5) && either.test(12) && !either.test(13), "any of");
        check(ModelCaches.allOf(List.of(even, small)) == both, "the same parts: one predicate");
        check(ModelCaches.anyOf(List.of(even, small)) == either, "and 'any' apart from 'all'");
        check(ModelCaches.allOf(List.of(small, even)) == both, "the same parts in another order: one predicate");
        List<Predicate<Integer>> parts = new ArrayList<>(List.of(even));
        Predicate<Integer> one = ModelCaches.allOf(parts);
        parts.add(small);
        check(one.test(12), "the caller's list may change afterwards");

        Object property = new String("facing");
        Predicate<Integer> first = ModelCaches.condition(property, "north", even);
        check(ModelCaches.condition(property, "north", small) == first, "one predicate per property and value");
        check(ModelCaches.condition(property, "!north", small) == small, "another value text");
        check(ModelCaches.condition(new String("facing"), "north", small) == small, "another property object");

        int[] made = {0};
        Object model = ModelCaches.model(List.of(both), p -> "model" + made[0]++);
        check(ModelCaches.model(List.of(both), p -> "model" + made[0]++) == model && made[0] == 1, "one model per part list");
        ModelCaches.begin();
        check(ModelCaches.allOf(List.of(even, small)) != both, "a new reload starts empty");
        long reload = ModelCaches.begin();
        List<String> early = List.of("early");
        Object kept0 = ModelCaches.model(early, p -> new Object());
        ModelCaches.end(reload);
        List<String> late = List.of("late");
        Object lateModel = ModelCaches.model(late, p -> new Object());
        check(ModelCaches.model(late, p -> new Object()) == lateModel, "a model baked later is shared too");
        check(kept0 != null && ModelCaches.model(early, p -> new Object()) != kept0, "the reload's own models are let go");
        long older = ModelCaches.begin();
        long newer = ModelCaches.begin();
        ModelCaches.end(older);
        Predicate<Integer> kept = ModelCaches.allOf(List.of(even, small));
        check(ModelCaches.allOf(List.of(even, small)) == kept, "a late older reload leaves the newer one open");
        ModelCaches.end(newer);
        check(ModelCaches.allOf(List.of(even, small)) == kept, "predicates stay until the next reload");
    }

    /** every shape built twice: merged exactly when it is the same shape, and nothing read from either changes */
    private static void shapes() {
        List<Supplier<VoxelShape>> kinds = List.of(
                () -> Shapes.box(0, 0, 0, 1, 0.3, 1),
                () -> Shapes.box(0, 0, 0, 1, 0.5, 1),
                () -> Shapes.box(0, 0, 0, 1, 0.7, 1),
                () -> Shapes.box(0.3, 0, 0, 1, 1, 1),
                () -> Shapes.box(0.1, 0.1, 0.1, 0.9, 0.9, 0.9),
                () -> Shapes.or(Shapes.box(0, 0, 0, 1, 0.3, 1), Shapes.box(0, 0.3, 0, 0.3, 1, 1)),
                () -> Shapes.or(Shapes.box(0, 0, 0, 1, 0.3, 1), Shapes.box(0.7, 0.3, 0, 1, 1, 1)));
        List<VoxelShape> first = kinds.stream().map(Supplier::get).toList();
        List<VoxelShape> second = kinds.stream().map(Supplier::get).toList();
        for (int i = 0; i < first.size(); i++)
            for (int j = 0; j < second.size(); j++) {
                boolean same = ShapeDedup.same(first.get(i), second.get(j));
                check(same == (i == j), "shapes " + i + " and " + j);
                if (!same) continue;
                check(!Shapes.joinIsNotEmpty(first.get(i), second.get(j), BooleanOp.NOT_SAME), "same space " + i);
                check(first.get(i).toAabbs().equals(second.get(j).toAabbs()), "same boxes " + i);
            }
        check(ShapeDedup.known(second.get(0)) == second.get(0), "nothing merged yet: the shape itself");
        int arrays = 0;
        for (int i = 0; i < first.size(); i++) {
            VoxelShape kept = first.get(i);
            VoxelShape duplicate = second.get(i);
            List<AABB> before = duplicate.toAabbs();
            check(ShapeDedup.collision(kept) == kept, "the first one is kept " + i);
            VoxelShape got = ShapeDedup.collision(duplicate);
            check(duplicate.toAabbs().equals(before) && got.toAabbs().equals(before), "boxes unchanged " + i);
            // as in FerriteCore only array shapes are merged: a box on eighths is a cube shape and stays itself
            boolean array = kept.getClass() == ArrayVoxelShape.class;
            check(got == (array ? kept : duplicate), "merged array shape " + i);
            if (!array) continue;
            arrays++;
            check(duplicate.shape == kept.shape, "parts shared " + i);
            check(ShapeDedup.known(kinds.get(i).get()) == kept, "looked up " + i);
        }
        check(arrays >= 4, "array shapes were among the cases: " + arrays);

        int sliced = 0;
        for (int i = 0; i < kinds.size(); i++) {
            VoxelShape[] one = faces(kinds.get(i).get());
            check(ShapeDedup.occlusion(one) == one, "first faces kept " + i);
            VoxelShape[] again = faces(kinds.get(i).get());
            List<List<AABB>> before = boxes(again);
            VoxelShape[] got = ShapeDedup.occlusion(again);
            check(boxes(got).equals(before), "same faces " + i);
            boolean slice = Arrays.stream(one).anyMatch(face -> face instanceof SliceShape);
            if (slice) sliced++;
            check(got == (slice || got == one ? one : again), "one face array " + i);
        }
        check(sliced >= 4, "sliced faces were among the cases: " + sliced);

        // two arrays with the same first face and another face different stay apart
        VoxelShape[] low = faces(kinds.get(0).get());
        VoxelShape[] mixed = faces(kinds.get(0).get());
        mixed[5] = Shapes.getFaceShape(Shapes.box(0, 0, 0, 1, 0.9, 1), Direction.EAST);
        ShapeDedup.occlusion(low);
        check(ShapeDedup.occlusion(mixed) == mixed, "one other face: its own array");
        check(ShapeDedup.occlusion(null) == null, "a state that does not occlude");
    }

    private static VoxelShape[] faces(VoxelShape shape) {
        VoxelShape[] faces = new VoxelShape[6];
        for (Direction side : Direction.values()) faces[side.ordinal()] = Shapes.getFaceShape(shape, side);
        return faces;
    }

    private static List<List<AABB>> boxes(VoxelShape[] faces) {
        return Arrays.stream(faces).map(VoxelShape::toAabbs).toList();
    }

    private static void quads() {
        int[] data = {1, 2, 3, 4, 5, 6, 7, 8};
        int[] copy = data.clone();
        int[] changed = data.clone();
        changed[7] = 9;
        long reload = ModelCaches.begin();
        check(ModelCaches.vertices(data) == data, "the first is kept");
        check(ModelCaches.vertices(copy) == data, "equal numbers: one array");
        check(ModelCaches.vertices(changed) == changed, "one other number: its own");
        int[] reversed = {8, 7, 6, 5, 4, 3, 2, 1};
        check(ModelCaches.vertices(reversed) == reversed, "order matters");
        ModelCaches.end(reload);
        int[] later = data.clone();
        check(ModelCaches.vertices(later) == later, "the reload's own table is dropped");
        check(ModelCaches.vertices(data.clone()) == later, "quads baked later share among themselves");
        for (int i = 0; i < 5000; i++) ModelCaches.vertices(new int[] {i, i});
        check(ModelCaches.vertices(data.clone()) == later, "kept through growth while in use");
    }

    /** the faster collection map walks in insertion order, gives the same tables and still answers vanilla's lookups */
    private static void collector() {
        Map<String, List<Object>> possible = Map.of("on", List.of(true, false), "n", List.of(0, 1));
        Map<Map<String, Object>, String> states = new dev.lull.merged.ferritecore.StateCollector<>();
        Map<Map<String, Object>, String> plain = new LinkedHashMap<>();
        for (Object on : possible.get("on"))
            for (Object n : possible.get("n")) {
                states.put(ImmutableMap.of("on", on, "n", n), on + "/" + n);
                plain.put(ImmutableMap.of("on", on, "n", n), on + "/" + n);
            }
        check(states.size() == 4 && new java.util.ArrayList<>(states.values()).equals(new java.util.ArrayList<>(plain.values())), "collector order");
        same("false/1", states.get(ImmutableMap.of("on", false, "n", 1)), "collector lookup");
        same("true/1", NeighborTables.tableFor(states, ImmutableMap.of("on", true, "n", 0), possible::get).get("n", 1), "table from collector");
    }

    private static void same(Object expected, Object actual, String what) {
        check(java.util.Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
