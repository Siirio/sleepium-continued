package dev.lull.merged.compat.mixin.skarriermobs;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.mixin.vanilla.EntityPersistentDataAccessor;
import net.mcreator.skarriermobs.init.SkarrierMobsModItems;
import net.mcreator.skarriermobs.procedures.ResisteelArmorEquippedEffectProcedure;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ResisteelArmorEquippedEffectProcedure.class},
   remap = false
)
public abstract class MixinSkarrierResisteelSet {
   @Inject(
      method = {"onEntityTick"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$skipUnarmouredEntities(LivingTickEvent event, CallbackInfo ci) {
      if (CompatConfig.skarriermobsLeanResisteelSetTracking && event != null) {
         LivingEntity entity = event.getEntity();
         if (entity != null && !sleepc$wearsResisteel(entity)) {
            CompoundTag data = entity instanceof EntityPersistentDataAccessor access ? access.sleepc$persistentData() : null;
            if (data == null || data.getDouble("ResisteelSetCompletion") == 0.0) {
               ci.cancel();
            }
         }
      }
   }

   @Unique
   private static boolean sleepc$wearsResisteel(LivingEntity entity) {
      return entity.getItemBySlot(EquipmentSlot.HEAD).getItem() == SkarrierMobsModItems.RESISTEEL_HELMET.get()
         || entity.getItemBySlot(EquipmentSlot.CHEST).getItem() == SkarrierMobsModItems.RESISTEEL_CHESTPLATE.get()
         || entity.getItemBySlot(EquipmentSlot.LEGS).getItem() == SkarrierMobsModItems.RESISTEEL_LEGGINGS.get()
         || entity.getItemBySlot(EquipmentSlot.FEET).getItem() == SkarrierMobsModItems.RESISTEEL_BOOTS.get();
   }
}
