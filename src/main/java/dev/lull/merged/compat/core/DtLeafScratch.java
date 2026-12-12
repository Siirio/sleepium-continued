package dev.lull.merged.compat.core;

import com.ferreusveritas.dynamictrees.api.cell.Cell;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DtLeafScratch {
   public static final Direction[] DIRECTIONS = Direction.values();
   private static final int MAX_THICK_RADIUS = 32;
   private static final VoxelShape[] THICK_SHAPES = new VoxelShape[33];
   private static final ThreadLocal<MutableBlockPos> HYDRATION_POS = ThreadLocal.withInitial(MutableBlockPos::new);
   private static final ThreadLocal<Cell[]> HYDRATION_CELLS = ThreadLocal.withInitial(() -> new Cell[6]);
   private static final ThreadLocal<MutableBlockPos> PLACEMENT_POS = ThreadLocal.withInitial(MutableBlockPos::new);
   private static final ThreadLocal<MutableBlockPos> LIGHT_POS = ThreadLocal.withInitial(MutableBlockPos::new);

   private DtLeafScratch() {
   }

   public static MutableBlockPos hydrationPos() {
      return HYDRATION_POS.get();
   }

   public static Cell[] hydrationCells() {
      return HYDRATION_CELLS.get();
   }

   public static MutableBlockPos placementPos() {
      return PLACEMENT_POS.get();
   }

   public static MutableBlockPos lightPos() {
      return LIGHT_POS.get();
   }

   public static VoxelShape thickTrunkShape(int radius) {
      return radius > 8 && radius <= 32 ? THICK_SHAPES[radius] : null;
   }

   static {
      for (int radius = 9; radius <= 32; radius++) {
         double r = radius / 16.0;
         THICK_SHAPES[radius] = Shapes.create(new AABB(0.5 - r, 0.0, 0.5 - r, 0.5 + r, 1.0, 0.5 + r));
      }
   }
}
