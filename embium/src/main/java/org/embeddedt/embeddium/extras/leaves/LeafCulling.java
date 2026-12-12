package org.embeddedt.embeddium.extras.leaves;

import me.jellysquid.mods.sodium.client.gui.options.TextProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Leaf culling after Sodium Leaf Culling 1.0.1 (toni, MIT), as part of the chunk mesher. */
public final class LeafCulling {
    private LeafCulling() {}

    public enum Quality implements TextProvider {
        NONE("none"), HOLLOW("hollow"), SOLID("solid"), SOLID_AGGRESSIVE("solid_aggressive");

        private final Component name;

        Quality(String key) {
            this.name = Component.translatable("options.leaf_culling." + key);
        }

        @Override
        public Component getLocalizedName() {
            return this.name;
        }

        public boolean isSolid() {
            return this == SOLID || this == SOLID_AGGRESSIVE;
        }
    }

    /**
     * Leaves or solid blocks on every side; the aggressive mode looks at the four horizontal sides only.
     */
    public static boolean enclosed(BlockGetter view, BlockPos pos, Quality quality) {
        BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
        for (Direction side : Direction.values()) {
            if (quality == Quality.SOLID_AGGRESSIVE && side.getAxis() == Direction.Axis.Y) continue;
            neighbor.setWithOffset(pos, side);
            BlockState state = view.getBlockState(neighbor);
            if (!(state.getBlock() instanceof LeavesBlock) && !state.isSolidRender(view, neighbor)) return false;
        }
        return true;
    }

    /** whether this face of a leaf block is left out of the mesh ({@code other} is the block it faces) */
    public static boolean hidesFace(BlockGetter view, BlockPos pos, Direction face, BlockPos otherPos, BlockState other, Quality quality) {
        if (!(other.getBlock() instanceof LeavesBlock)) return false;
        if (quality == Quality.HOLLOW) {
            // hollow: a face is left out when the two blocks behind it are both leaves
            return view.getBlockState(new BlockPos.MutableBlockPos().setWithOffset(otherPos, face)).getBlock() instanceof LeavesBlock;
        }
        return quality.isSolid() && enclosed(view, otherPos, quality);
    }
}
