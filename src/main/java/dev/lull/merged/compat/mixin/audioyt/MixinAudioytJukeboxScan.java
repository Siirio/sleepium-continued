package dev.lull.merged.compat.mixin.audioyt;

import SCP.audioyt_1_20_1.events.JukeboxMonitor;
import SCP.audioyt_1_20_1.item.DiscData;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.PatchLog;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AudioYT scans a 33 x 17 x 33 box around every player every 5 server ticks with one getBlockState per block. Here the same
 * loops run in the same order (x, then y, then z) but a whole 16-wide run of z is skipped when its chunk section cannot hold a
 * jukebox (the section is all air, or no entry of its palette is a jukebox: LevelChunkSection.maybeHas). Every block that is
 * tested, and every callback that follows, is the same as before; a debug world, where getBlockState does not read the
 * sections, keeps the original method.
 */
@Mixin(
   value = {JukeboxMonitor.class},
   remap = false
)
public abstract class MixinAudioytJukeboxScan {
   private static final int RADIUS = 16;
   private static final int HEIGHT = 8;

   @Shadow
   @Final
   private static Map<GlobalPos, DiscData.Value> lastKnownValues;

   @Shadow
   private static void handleStackChange(ServerLevel world, BlockPos pos, ItemStack currentStack, DiscData.Value lastValue, DiscData.Value curValue) {
   }

   @Shadow
   private static void handleValueChange(ServerLevel world, BlockPos pos, DiscData.Value newValueOrNull) {
   }

   @Shadow
   private static ItemStack safeGetItem(JukeboxBlockEntity jukebox) {
      return null;
   }

   @Shadow
   private static DiscData.Value safeGetDiscValue(ItemStack stack) {
      return null;
   }

   @Inject(
      method = {"scanNearbyJukeboxes"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipSectionsWithoutJukeboxes(ServerLevel world, CallbackInfo ci) {
      if (CompatConfig.audioytSkipEmptyJukeboxSections && !world.isDebug()) {
         PatchLog.applied("audioyt.skipEmptyJukeboxSections", "jukebox scan skips chunk sections that cannot hold a jukebox");
         List<ServerPlayer> players = world.players();
         if (!players.isEmpty()) {
            for (ServerPlayer player : players) {
               sleepc$scanAround(world, player.blockPosition());
            }
         }

         ci.cancel();
      }
   }

   @Unique
   private static void sleepc$scanAround(ServerLevel world, BlockPos center) {
      int minBuild = world.getMinBuildHeight();
      int maxBuild = world.getMaxBuildHeight();
      int yLow = Math.max(center.getY() - HEIGHT, minBuild);
      int yHigh = Math.min(center.getY() + HEIGHT, maxBuild - 1);
      if (yLow > yHigh) {
         return;
      }

      int cx = center.getX();
      int cz = center.getZ();
      int chunkX0 = cx - RADIUS >> 4;
      int chunkZ0 = cz - RADIUS >> 4;
      int chunksX = (cx + RADIUS >> 4) - chunkX0 + 1;
      int chunksZ = (cz + RADIUS >> 4) - chunkZ0 + 1;
      int sectionLow = world.getSectionIndex(yLow);
      int sectionCount = world.getSectionIndex(yHigh) - sectionLow + 1;
      // the same chunk reads as the original makes (a chunk is requested whenever a block of it is inside the build height)
      boolean[] mayHold = new boolean[chunksX * chunksZ * sectionCount];
      boolean any = false;
      for (int i = 0; i < chunksX; i++) {
         for (int j = 0; j < chunksZ; j++) {
            LevelChunk chunk = world.getChunk(chunkX0 + i, chunkZ0 + j);
            for (int s = 0; s < sectionCount; s++) {
               LevelChunkSection section = chunk.getSection(sectionLow + s);
               boolean may = !section.hasOnlyAir() && section.maybeHas(state -> state.is(Blocks.JUKEBOX));
               mayHold[(i * chunksZ + j) * sectionCount + s] = may;
               any |= may;
            }
         }
      }

      if (!any) {
         return;
      }

      for (int x = -RADIUS; x <= RADIUS; x++) {
         int bx = cx + x;
         int i = (bx >> 4) - chunkX0;
         for (int y = -HEIGHT; y <= HEIGHT; y++) {
            int by = center.getY() + y;
            if (by < minBuild || by >= maxBuild) {
               continue;
            }

            int s = world.getSectionIndex(by) - sectionLow;
            for (int j = 0; j < chunksZ; j++) {
               if (!mayHold[(i * chunksZ + j) * sectionCount + s]) {
                  continue;
               }

               int zFrom = Math.max(cz - RADIUS, (chunkZ0 + j) << 4);
               int zTo = Math.min(cz + RADIUS, ((chunkZ0 + j) << 4) + 15);
               for (int bz = zFrom; bz <= zTo; bz++) {
                  sleepc$visit(world, new BlockPos(bx, by, bz));
               }
            }
         }
      }
   }

   /** the body of the original innermost loop, unchanged */
   @Unique
   private static void sleepc$visit(ServerLevel world, BlockPos pos) {
      if (world.getBlockState(pos).is(Blocks.JUKEBOX) && world.getBlockEntity(pos) instanceof JukeboxBlockEntity jukebox) {
         ItemStack stack = safeGetItem(jukebox);
         if (stack == null || stack.isEmpty()) {
            handleValueChange(world, pos, null);
         } else if (!DiscData.has(stack)) {
            handleValueChange(world, pos, null);
         } else {
            DiscData.Value curValue = safeGetDiscValue(stack);
            if (curValue == null) {
               handleValueChange(world, pos, null);
            } else {
               GlobalPos gPos = GlobalPos.of(world.dimension(), pos.immutable());
               if (!JukeboxMonitor.isTracked(world, pos)) {
                  JukeboxMonitor.addJukebox(world, pos);
                  lastKnownValues.put(gPos, curValue);
               } else {
                  DiscData.Value lastValue = lastKnownValues.get(gPos);
                  if (!Objects.equals(curValue, lastValue)) {
                     handleStackChange(world, pos, stack, lastValue, curValue);
                  }
               }
            }
         }
      }
   }
}
