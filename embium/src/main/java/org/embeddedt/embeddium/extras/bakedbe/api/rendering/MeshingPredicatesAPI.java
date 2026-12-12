package org.embeddedt.embeddium.extras.bakedbe.api.rendering;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.ApiStatus.Internal;

public class MeshingPredicatesAPI {
   private static final List<Predicate<BlockEntity>> PREDICATES = new CopyOnWriteArrayList<>();

   public static void registerPredicate(Predicate<BlockEntity> predicate) {
      PREDICATES.add(predicate);
   }

   @Internal
   public static boolean shouldMesh(BlockEntity be) {
      for (Predicate<BlockEntity> predicate : PREDICATES) {
         try {
            if (!predicate.test(be)) {
               return false;
            }
         } catch (Exception var4) {
            BakedBlockEntities.LOGGER.error("Error occurred while testing meshing predicate", var4);
         }
      }

      return true;
   }
}
