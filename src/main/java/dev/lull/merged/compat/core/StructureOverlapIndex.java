package dev.lull.merged.compat.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A copy of the placed-structure set of No Structure Overlap, grouped by 256 block cells in x and z. A query reads the 3 x 3
 * cells that can hold a record within 160 blocks and applies the original test to those records, so the answer is the same
 * as walking the whole set.
 */
public final class StructureOverlapIndex {
   private static final int RADIUS_XZ = 160;
   private static final int RADIUS_Y = 40;
   private record Entry(int x, int y, int z, String id) {
   }

   private static final ConcurrentHashMap<Long, Set<Entry>> CELLS = new ConcurrentHashMap<>();

   private StructureOverlapIndex() {
   }

   private static long key(int cellX, int cellZ) {
      return ((long)cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
   }

   public static void add(int x, int y, int z, String id) {
      CELLS.computeIfAbsent(key(Math.floorDiv(x, 256), Math.floorDiv(z, 256)), k -> ConcurrentHashMap.newKeySet()).add(new Entry(x, y, z, id));
   }

   public static void clear() {
      CELLS.clear();
   }

   public static boolean collides(int x, int y, int z, String id) {
      int cx0 = Math.floorDiv(x - RADIUS_XZ, 256);
      int cx1 = Math.floorDiv(x + RADIUS_XZ, 256);
      int cz0 = Math.floorDiv(z - RADIUS_XZ, 256);
      int cz1 = Math.floorDiv(z + RADIUS_XZ, 256);
      for (int cx = cx0; cx <= cx1; cx++) {
         for (int cz = cz0; cz <= cz1; cz++) {
            Set<Entry> cell = CELLS.get(key(cx, cz));
            if (cell != null) {
               for (Entry other : cell) {
                  if (!other.id.equals(id) && Math.abs(other.x - x) <= RADIUS_XZ && Math.abs(other.z - z) <= RADIUS_XZ && Math.abs(other.y - y) <= RADIUS_Y) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }
}
