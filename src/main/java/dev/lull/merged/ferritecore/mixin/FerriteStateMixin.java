package dev.lull.merged.ferritecore.mixin;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableTable;
import com.google.common.collect.Table;
import dev.lull.merged.ferritecore.NeighborTables;
import dev.lull.merged.ferritecore.StateMaps;
import dev.lull.merged.ferritecore.Switches;
import java.util.Map;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** compact property maps and per-block neighbour arrays; setValue and getValue stay vanilla's own code */
@Mixin(StateHolder.class)
public abstract class FerriteStateMixin<O, S> {
    @Shadow @Final @Mutable private ImmutableMap<Property<?>, Comparable<?>> values;
    @Shadow private Table<Property<?>, Comparable<?>, S> neighbours;

    @Inject(method = "populateNeighbours", at = @At("HEAD"), cancellable = true)
    private void sleep$compact(Map<Map<Property<?>, Comparable<?>>, S> states, CallbackInfo ci) {
        if (neighbours != null) return;   // vanilla throws
        // a block with one state has no neighbour: vanilla's table is empty
        Table<Property<?>, Comparable<?>, S> table = states.size() == 1
                ? ImmutableTable.of()
                : NeighborTables.tableFor(states, values, property -> property.getPossibleValues());
        if (Switches.PROPERTY_MAPS) values = StateMaps.compact(values, table);
        if (!Switches.NEIGHBORS || table == null) return;
        neighbours = table;
        ci.cancel();
    }
}
