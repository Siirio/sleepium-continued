package dev.lull.merged.ferritecore;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;

/**
 * A finished model keeps its builder's quad lists, grown to ten slots for one quad. They become immutable lists of the
 * exact size, every empty one the same instance, and a model with no culled quad gets the one empty side map (FerriteCore's
 * modelSides; MIT, Copyright (c) 2020 malte0811, see LICENSE beside this file). Only plain ArrayLists are replaced: a
 * list class of a mod's own may fill itself later.
 */
public final class ModelSides {
    private static final Direction[] SIDES = Direction.values();
    private static final Map<Direction, List<BakedQuad>> EMPTY = new EnumMap<>(Direction.class);

    static {
        for (Direction side : SIDES) EMPTY.put(side, List.of());
    }

    private ModelSides() {}

    public static List<BakedQuad> unculled(List<BakedQuad> quads) {
        if (quads == null || quads.getClass() != ArrayList.class) return quads;
        for (BakedQuad quad : quads) {
            if (quad == null) {   // an immutable list takes no null
                ((ArrayList<BakedQuad>) quads).trimToSize();
                return quads;
            }
        }
        return List.copyOf(quads);
    }

    public static Map<Direction, List<BakedQuad>> culled(Map<Direction, List<BakedQuad>> bySide) {
        if (bySide == null || bySide.getClass() != EnumMap.class) return bySide;
        // the map handed in stays as it is: a builder that keeps building after build() still adds to its own lists
        Map<Direction, List<BakedQuad>> copy = null;
        boolean empty = true;
        for (Direction side : SIDES) {
            List<BakedQuad> quads = bySide.get(side);
            List<BakedQuad> kept = unculled(quads);
            if (kept != quads) {
                if (copy == null) copy = new EnumMap<>(bySide);
                copy.put(side, kept);
            }
            empty &= kept != null && kept.isEmpty();
        }
        if (copy == null) return bySide;
        return empty ? EMPTY : copy;
    }
}
