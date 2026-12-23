package dev.lull.unit;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Table;
import dev.lull.merged.ferritecore.ModelCaches;
import dev.lull.merged.ferritecore.ShapeDedup;
import dev.lull.merged.ferritecore.NeighborTables;
import dev.lull.merged.ferritecore.Shared;
import java.util.ArrayList;
import java.util.Arrays;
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
        sharedData();
        modelCaches();
        shapes();
        quads();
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
        ModelCaches.end();
        Predicate<Integer> outside = n -> true;
        check(ModelCaches.allOf(List.of(outside)) != ModelCaches.allOf(List.of(outside)), "outside a reload nothing is kept");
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
        check(ModelCaches.allOf(List.of(small, even)) != both, "parts keep their order");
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
        ModelCaches.end();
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
            check(got == (slice ? one : again), "one face array " + i);
        }
        check(sliced >= 4, "sliced faces were among the cases: " + sliced);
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
        check(ModelCaches.vertices(data) == data && ModelCaches.vertices(copy) == copy, "outside a reload every quad keeps its own");
        ModelCaches.begin();
        check(ModelCaches.vertices(data) == data, "the first is kept");
        check(ModelCaches.vertices(copy) == data, "equal numbers: one array");
        check(ModelCaches.vertices(changed) == changed, "one other number: its own");
        int[] reversed = {8, 7, 6, 5, 4, 3, 2, 1};
        check(ModelCaches.vertices(reversed) == reversed, "order matters");
        ModelCaches.end();
        int[] later = data.clone();
        check(ModelCaches.vertices(later) == later, "dropped after the reload");
    }

    private static void same(Object expected, Object actual, String what) {
        check(java.util.Objects.equals(expected, actual), what + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
