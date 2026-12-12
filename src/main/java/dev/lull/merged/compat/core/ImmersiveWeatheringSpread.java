package dev.lull.merged.compat.core;

import com.ordana.immersive_weathering.blocks.cracked.Crackable.CrackLevel;
import com.ordana.immersive_weathering.blocks.mossy.Mossable.MossLevel;
import com.ordana.immersive_weathering.configs.CommonConfigs;
import com.ordana.immersive_weathering.data.block_growths.growths.ConfigurableBlockGrowth;
import com.ordana.immersive_weathering.reg.ModTags;
import com.ordana.immersive_weathering.util.PatchSpreader;
import com.ordana.immersive_weathering.util.Weatherable;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.material.FluidState;

public final class ImmersiveWeatheringSpread {
   private static final long MULTIPLIER = 25214903917L;
   private static final long MASK = 281474976710655L;
   private static final int NONE = 0;
   private static final int WEATHER = 1;
   private static final int PREVENT = 2;
   private static final int ALWAYS = 3;
   private static final int LOW = 1;
   private static final int MEDIUM = 2;
   private static final int HIGH = 3;
   private static final int IDENTITY = 181896;
   private static final Direction[] DIRECTIONS = Direction.values();
   private static final BlockState VOID_AIR = Blocks.VOID_AIR.defaultBlockState();
   private static final BlockState AIR = Blocks.AIR.defaultBlockState();
   private static final int MAX_RADIUS = 16;
   private static final int OFFSET_BIAS = 512;
   private static final ThreadLocal<ImmersiveWeatheringSpread.AreaScratch> AREA = ThreadLocal.withInitial(ImmersiveWeatheringSpread.AreaScratch::new);

   private ImmersiveWeatheringSpread() {
   }

   public static long scramble(long seed) {
      return (seed ^ 25214903917L) & 281474976710655L;
   }

   public static long step(long seed) {
      return seed * 25214903917L + 11L & 281474976710655L;
   }

   public static float toFloat(long seed) {
      return (int)(seed >>> 24) / 1.6777216E7F;
   }

   public static boolean moss(boolean hasTicked, BlockPos pos, Level level, int maxRecursion) {
      return wanted(
         false,
         hasTicked,
         pos,
         level,
         maxRecursion,
         (Double)CommonConfigs.MOSS_INTERESTS_FOR_FACE.get(),
         (Double)CommonConfigs.MOSS_PATCHINESS.get(),
         (Double)CommonConfigs.MOSS_IMMUNE_CHANCE.get(),
         (Boolean)CommonConfigs.MOSS_NEEDS_AIR.get()
      );
   }

   public static boolean crack(boolean hasTicked, BlockPos pos, Level level, int maxRecursion) {
      return wanted(
         true,
         hasTicked,
         pos,
         level,
         maxRecursion,
         (Double)CommonConfigs.CRACK_INTERESTS_FOR_FACE.get(),
         (Double)CommonConfigs.CRACK_PATCHINESS.get(),
         (Double)CommonConfigs.CRACK_IMMUNE_CHANCE.get(),
         (Boolean)CommonConfigs.CRACK_NEEDS_AIR.get()
      );
   }

   private static boolean wanted(
      boolean crack,
      boolean hasTicked,
      BlockPos pos,
      Level level,
      int maxRecursion,
      double directionChance,
      double highChance,
      double immuneChance,
      boolean needsAir
   ) {
      long seed = scramble(Mth.getSeed(pos));
      seed = step(seed);
      int wantedDirs = directionCount(toFloat(seed), (float)directionChance);
      int perm = 181896;

      for (int i = 6; i > 1; i--) {
         seed = step(seed);
         int j = (int)(seed >>> 17);
         int m = i - 1;
         if ((i & m) == 0) {
            j = (int)((long)i * j >> 31);
         } else {
            for (int u = j; u - (j = u % i) + m < 0; u = (int)(seed >>> 17)) {
               seed = step(seed);
            }
         }

         int a = perm >>> 3 * (i - 1) & 7;
         int b = perm >>> 3 * j & 7;
         perm = perm & ~(7 << 3 * (i - 1)) & ~(7 << 3 * j) | b << 3 * (i - 1) | a << 3 * j;
      }

      int sus = 0;

      for (int i = 0; i < 6; i++) {
         int susceptibility;
         if (i < wantedDirs) {
            seed = step(seed);
            susceptibility = toFloat(seed) < highChance ? 3 : 2;
         } else {
            susceptibility = 1;
         }

         sus |= susceptibility << 2 * (perm >>> 3 * i & 7);
      }

      if (hasTicked) {
         seed = step(seed);
         if (toFloat(seed) < immuneChance) {
            return false;
         }
      }

      MutableBlockPos cursor = new MutableBlockPos();
      boolean hasAir = false;
      boolean any = false;
      boolean always = false;

      for (int d = 0; d < 6; d++) {
         cursor.setWithOffset(pos, DIRECTIONS[d]);
         BlockState state = level.getBlockState(cursor);
         if (needsAir && !hasAir) {
            hasAir = !state.isRedstoneConductor(level, pos);
         }

         int effect = effect(crack, sus >>> 2 * d & 3, state, level, cursor, maxRecursion);
         if (effect == 2) {
            return false;
         }

         if (effect != 0) {
            any = true;
            if (effect == 3) {
               always = true;
            }
         }
      }

      return needsAir && !always && !hasAir ? false : any;
   }

   private static int directionCount(float r, float a) {
      for (int x = 0; x <= 6; x++) {
         float value = -0.023809524F * (x * (12.0F * a - 2.0F * a - 12.0F + 1.0F) + x * x * (1.0F - 2.0F * a) + (2.0F * a * 6.0F - 12.0F));
         if (r < value) {
            return x;
         }
      }

      return 0;
   }

   private static int effect(boolean crack, int sus, BlockState state, Level level, MutableBlockPos cursor, int maxRecursion) {
      if (sus >= 2 && state.is(crack ? ModTags.CRACKED : ModTags.MOSSY)) {
         return 1;
      } else {
         if (sus == 3 && maxRecursion > 0 && state.getBlock() instanceof Weatherable weatherable && weatherable.isWeathering(state)) {
            PatchSpreader<?> spreader = crack
               ? (PatchSpreader)weatherable.getPatchSpreader(CrackLevel.class).orElse(null)
               : (PatchSpreader)weatherable.getPatchSpreader(MossLevel.class).orElse(null);
            if (spreader != null && spreader.getWantedWeatheringState(false, cursor.immutable(), level, maxRecursion - 1)) {
               return 1;
            }
         }

         FluidState fluid = state.getFluidState();
         if (crack) {
            return !fluid.is(FluidTags.LAVA) && !(state.getBlock() instanceof FireBlock) && !state.is(ModTags.CRACK_SOURCE) ? 0 : 3;
         } else if (fluid.is(FluidTags.LAVA)) {
            return 2;
         } else {
            return !state.is(ModTags.MOSS_SOURCE) && !fluid.is(FluidTags.WATER) ? 0 : 3;
         }
      }
   }

   public static boolean fits(int rx, int ry, int rz) {
      return rx >= 0 && ry >= 0 && rz >= 0 && rx <= 16 && ry <= 16 && rz <= 16;
   }

   public static boolean area(
      BlockPos originalPos,
      Level level,
      ConfigurableBlockGrowth config,
      int rx,
      int ry,
      int rz,
      int requiredAmount,
      Optional<Integer> yOffset,
      Optional<RuleTest> mustHave,
      Optional<RuleTest> mustNotHave,
      Optional<HolderSet<Block>> included
   ) {
      BlockPos pos = yOffset.isPresent() ? originalPos.above(yOffset.get()) : originalPos;
      ImmersiveWeatheringSpread.AreaScratch scratch = AREA.get();
      long posSeed = Mth.getSeed(pos);
      int size = scratch.shuffle(rx, ry, rz, posSeed);
      int[] order = scratch.order;
      LegacyRandomSource random = scratch.random;
      random.setSeed(posSeed);
      RuleTest have = mustHave.orElse(null);
      RuleTest notHave = mustNotHave.orElse(null);
      HolderSet<Block> extra = included.orElse(null);
      Set<Block> possible = config.getPossibleBlocks();
      boolean hasRequirement = have == null;
      boolean server = level instanceof ServerLevel && !level.isDebug();
      MutableBlockPos cursor = scratch.cursor;
      int px = pos.getX();
      int py = pos.getY();
      int pz = pos.getZ();
      LevelChunk chunk = null;
      int chunkX = 0;
      int chunkZ = 0;
      LevelChunkSection section = null;
      int sectionKey = Integer.MIN_VALUE;
      int count = 0;

      for (int i = 0; i < size; i++) {
         int offset = order[i];
         int x = px + (offset >>> 20) - 512;
         int y = py + (offset >>> 10 & 1023) - 512;
         int z = pz + (offset & 1023) - 512;
         cursor.set(x, y, z);
         BlockState state;
         if (!server) {
            state = level.getBlockState(cursor);
         } else if (level.isOutsideBuildHeight(y)) {
            state = VOID_AIR;
         } else {
            int cx = x >> 4;
            int cz = z >> 4;
            if (chunk == null || cx != chunkX || cz != chunkZ) {
               chunk = level.getChunk(cx, cz);
               chunkX = cx;
               chunkZ = cz;
               sectionKey = Integer.MIN_VALUE;
            }

            int index = chunk.getSectionIndex(y);
            if (index != sectionKey) {
               sectionKey = index;
               LevelChunkSection[] sections = chunk.getSections();
               section = index >= 0 && index < sections.length && !sections[index].hasOnlyAir() ? sections[index] : null;
            }

            state = section == null ? AIR : section.getBlockState(x & 15, y & 15, z & 15);
         }

         if (possible.contains(state.getBlock()) || extra != null && state.is(extra)) {
            count++;
         }

         if (!hasRequirement && have.test(state, random)) {
            hasRequirement = true;
            if (requiredAmount == -1) {
               break;
            }
         } else if (notHave != null && notHave.test(state, random)) {
            return false;
         }

         if (count >= requiredAmount) {
            return false;
         }
      }

      return hasRequirement;
   }

   private static int[] template(int rx, int ry, int rz) {
      int[] values = new int[(2 * rx + 1) * (2 * ry + 1) * (2 * rz + 1)];
      int cursor = 0;
      int total = rx + ry + rz;

      for (int depth = 0; depth <= total; depth++) {
         int maxX = Math.min(rx, depth);

         for (int x = -maxX; x <= maxX; x++) {
            int maxY = Math.min(ry, depth - Math.abs(x));

            for (int y = -maxY; y <= maxY; y++) {
               int z = depth - Math.abs(x) - Math.abs(y);
               if (z <= rz) {
                  values[cursor++] = pack(x, y, z);
                  if (z != 0) {
                     values[cursor++] = pack(x, y, -z);
                  }
               }
            }
         }
      }

      if (cursor != values.length) {
         throw new IllegalStateException("Area template " + rx + "x" + ry + "x" + rz + " filled " + cursor + " of " + values.length);
      } else {
         return values;
      }
   }

   private static int pack(int x, int y, int z) {
      return x + 512 << 20 | y + 512 << 10 | z + 512;
   }

   private static final class AreaScratch {
      private final Int2ObjectOpenHashMap<int[]> templates = new Int2ObjectOpenHashMap();
      private final LegacyRandomSource random = new LegacyRandomSource(0L);
      private final MutableBlockPos cursor = new MutableBlockPos();
      private int[] order = new int[0];
      private int lastKey = -1;
      private int[] lastTemplate;

      int shuffle(int rx, int ry, int rz, long posSeed) {
         int key = rx | ry << 10 | rz << 20;
         int[] template = this.lastTemplate;
         if (key != this.lastKey) {
            template = (int[])this.templates.get(key);
            if (template == null) {
               template = ImmersiveWeatheringSpread.template(rx, ry, rz);
               this.templates.put(key, template);
            }

            this.lastKey = key;
            this.lastTemplate = template;
         }

         int size = template.length;
         if (this.order.length < size) {
            this.order = new int[size];
         }

         int[] order = this.order;
         System.arraycopy(template, 0, order, 0, size);
         long seed = ImmersiveWeatheringSpread.scramble(posSeed);

         for (int i = size; i > 1; i--) {
            seed = ImmersiveWeatheringSpread.step(seed);
            int r = (int)(seed >>> 17);
            int m = i - 1;
            if ((i & m) == 0) {
               r = (int)((long)i * r >> 31);
            } else {
               for (int u = r; u - (r = u % i) + m < 0; u = (int)(seed >>> 17)) {
                  seed = ImmersiveWeatheringSpread.step(seed);
               }
            }

            int value = order[m];
            order[m] = order[r];
            order[r] = value;
         }

         return size;
      }
   }
}
