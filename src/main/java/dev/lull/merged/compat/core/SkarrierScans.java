package dev.lull.merged.compat.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;

public final class SkarrierScans {
   public static List<Entity> playersIn(LevelAccessor level, AABB box, Predicate<? super Entity> filter) {
      List<Entity> hits = null;

      for (Player player : level.players()) {
         if (player.getBoundingBox().intersects(box) && filter.test(player)) {
            if (hits == null) {
               hits = new ArrayList<>(2);
            }

            hits.add(player);
         }
      }

      return hits == null ? List.of() : hits;
   }

   public static List<Entity> targetIn(Entity self, AABB box, Predicate<? super Entity> filter) {
      if (self instanceof Mob mob) {
         LivingEntity target = mob.getTarget();
         return target != null && target.getBoundingBox().intersects(box) && filter.test(target) ? List.of(target) : List.of();
      } else {
         return List.of();
      }
   }

   public static List<Entity> ownerIn(Entity self, AABB box, Predicate<? super Entity> filter) {
      if (self instanceof TamableAnimal tamable) {
         LivingEntity owner = tamable.getOwner();
         return owner != null && owner.getBoundingBox().intersects(box) && filter.test(owner) ? List.of(owner) : List.of();
      } else {
         return List.of();
      }
   }

   public static Predicate<Entity> tagged(TagKey<EntityType<?>> tag, Predicate<? super Entity> filter) {
      return entity -> entity.getType().is(tag) && filter.test(entity);
   }

   private SkarrierScans() {
   }
}
