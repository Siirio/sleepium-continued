package dev.lull.merged.compat.mixin.sophisticatedbackpacks;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.mixin.vanilla.EntityPersistentDataAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.common.EntityBackpackAdditionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {EntityBackpackAdditionHandler.class},
   remap = false
)
public abstract class MixinSbpEntityBackpackAdditions {
   @Unique
   private static boolean sleepc$hasBackpackData(LivingEntity entity) {
      CompoundTag data = ((EntityPersistentDataAccessor)(Object)entity).sleepc$persistentData();
      return data != null && data.contains("sophisticatedbackpacks", 10);
   }

   @Inject(
      method = {"onLivingUpdate"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipEntitiesWithoutBackpackData(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.sophisticatedbackpacksSkipEntityDataChecks) {
         LivingEntity entity = event.getEntity();
         if (entity != null && !sleepc$hasBackpackData(entity)) {
            ci.cancel();
         }
      }
   }

   @Inject(
      method = {"removeBackpackUuid"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipLeaveWithoutBackpackData(Monster entity, Level level, CallbackInfo ci) {
      if (CompatConfig.sophisticatedbackpacksSkipEntityDataChecks) {
         if (entity != null && !sleepc$hasBackpackData(entity)) {
            ci.cancel();
         }
      }
   }
}
