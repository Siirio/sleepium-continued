package dev.lull.merged.compat.core;

import fr.madu59.fwa.Animations.Bucket;
import fr.madu59.fwa.anims.Animation;
import fr.madu59.fwa.config.SettingsManager;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FwaLod {
   public static volatile boolean enabled = true;
   public static volatile int distance = 64;
   public static final int HYSTERESIS = 8;
   public static final int UNKNOWN = 0;
   public static final int ANIMATED = 1;
   public static final int BAKED = 2;
   private static final int SETTLE_FRAMES = 6;
   private static final int RETRY_FRAMES = 40;
   private static final int REBUILD_FRAMES = 20;
   private static final int MOVE = 8;
   private static volatile double camX;
   private static volatile double camY;
   private static volatile double camZ;
   private static volatile long frame;
   private static volatile boolean dirty = true;
   private static long builtFrame;
   private static double builtX;
   private static double builtY;
   private static double builtZ;
   private static final ArrayList<Entry<Long, Bucket>> ACTIVE = new ArrayList<>();
   private static final Set<Entry<Long, Bucket>> ACTIVE_VIEW = new AbstractSet<Entry<Long, Bucket>>() {
      @Override
      public Iterator<Entry<Long, Bucket>> iterator() {
         return FwaLod.ACTIVE.iterator();
      }

      @Override
      public int size() {
         return FwaLod.ACTIVE.size();
      }
   };

   private FwaLod() {
   }

   public static void changed() {
      dirty = true;
   }

   public static Set<Entry<Long, Bucket>> activeSections(Set<Entry<Long, Bucket>> all) {
      double dx = camX - builtX;
      double dy = camY - builtY;
      double dz = camZ - builtZ;
      if (dirty || frame - builtFrame >= 20L || dx * dx + dy * dy + dz * dz > 64.0) {
         dirty = false;
         builtFrame = frame;
         builtX = camX;
         builtY = camY;
         builtZ = camZ;
         ACTIVE.clear();

         for (Entry<Long, Bucket> entry : all) {
            if (!idle(entry.getValue())) {
               ACTIVE.add(entry);
            }
         }
      }

      return ACTIVE_VIEW;
   }

   private static boolean idle(Bucket bucket) {
      double limit = distance + 8 + 8;
      double unseen = ((Integer)SettingsManager.INFINITE_ANIMATION_RENDER_DISTANCE.getValue()).intValue()
            * Math.max(1.0F, (Float)SettingsManager.SHADOW_ANIMATION_RENDER_DISTANCE.getValue())
         + 8.0F;

      for (Animation animation : bucket.getAnimations()) {
         if (!animation.hasInfiniteAnimation() || animation.isForRemoval()) {
            return false;
         }

         BlockPos pos = animation.getPos();
         double dx = pos.getX() + 0.5 - camX;
         double dy = pos.getY() + 0.5 - camY;
         double dz = pos.getZ() + 0.5 - camZ;
         if (!(dx * dx + dy * dy + dz * dz > unseen * unseen)) {
            FwaLod.State state = (FwaLod.State)animation;
            if (state.sleepc$lodState() != 2 || frame - state.sleepc$lodChanged() <= 6L || dx * dx + dz * dz <= limit * limit) {
               return false;
            }
         }
      }

      return true;
   }

   public static void beginFrame(Vec3 camera) {
      camX = camera.x;
      camY = camera.y;
      camZ = camera.z;
      frame++;
   }

   public static boolean far(BlockPos pos, int state) {
      double limit = distance + (state == 1 ? 8 : 0);
      double dx = pos.getX() + 0.5 - camX;
      double dz = pos.getZ() + 0.5 - camZ;
      return dx * dx + dz * dz > limit * limit;
   }

   public static boolean meshDecision(FwaLod.State animation, BlockPos pos) {
      boolean baked = far(pos, animation.sleepc$lodState());
      int next = baked ? 2 : 1;
      if (animation.sleepc$lodState() != next) {
         animation.sleepc$lodState(next, frame);
      }

      return baked;
   }

   public static boolean skipRender(FwaLod.State animation, BlockPos pos, AABB box) {
      int state = animation.sleepc$lodState();
      if (state == 0) {
         return false;
      } else {
         boolean wantBaked = far(pos, state);
         if (wantBaked != (state == 2) && frame - animation.sleepc$lodRequested() > 40L) {
            animation.sleepc$lodRequested(frame);
            int sx = pos.getX() >> 4;
            int sz = pos.getZ() >> 4;
            int minY = (int)Math.floor(box.minY) >> 4;
            int maxY = (int)Math.floor(box.maxY) >> 4;

            for (int sy = minY; sy <= maxY; sy++) {
               Minecraft.getInstance().levelRenderer.setSectionDirty(sx, sy, sz);
            }
         }

         return state == 2 && frame - animation.sleepc$lodChanged() > 6L;
      }
   }

   public interface State {
      int sleepc$lodState();

      void sleepc$lodState(int var1, long var2);

      long sleepc$lodChanged();

      long sleepc$lodRequested();

      void sleepc$lodRequested(long var1);
   }
}
