package dev.lull.merged.compat.mixin.curios;

import com.google.common.collect.Multimap;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CurioCachedModifierHolder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotAttribute;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability.CurioInventoryWrapper;

@Mixin(
   value = {CurioInventoryWrapper.class},
   remap = false
)
public abstract class MixinCurioInventoryCachedPurge implements ICuriosItemHandler {
   @Inject(
      method = {"clearCachedSlotModifiers"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$purgeStaleCachedOnly(CallbackInfo ci) {
      if (CompatConfig.curiosReconcileCachedSlotModifiers) {
         ci.cancel();
         Map<String, ICurioStacksHandler> curios = this.getCurios();
         List<ICurioStacksHandler> due = null;

         for (ICurioStacksHandler handler : curios.values()) {
            if (!handler.getCachedModifiers().isEmpty() && !(handler instanceof CurioCachedModifierHolder holder && holder.sleepc$skipCachedPurgeOnce())) {
               if (due == null) {
                  due = new ArrayList<>(2);
               }

               due.add(handler);
            }
         }

         if (due != null) {
            Map<String, Set<UUID>> live = this.sleepc$liveSlotModifiers(curios);

            for (ICurioStacksHandler handlerx : due) {
               Set<UUID> keep = live.get(handlerx.getIdentifier());
               if (keep != null) {
                  handlerx.getCachedModifiers().removeIf(modifier -> keep.contains(modifier.getId()));
               }

               handlerx.clearCachedModifiers();
            }
         }
      }
   }

   @Unique
   private Map<String, Set<UUID>> sleepc$liveSlotModifiers(Map<String, ICurioStacksHandler> curios) {
      Map<String, Set<UUID>> live = new HashMap<>();
      LivingEntity wearer = this.getWearer();

      for (Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
         ICurioStacksHandler handler = entry.getValue();
         IDynamicStackHandler stacks = handler.getStacks();
         NonNullList<Boolean> renders = handler.getRenders();
         int i = 0;

         for (int slots = stacks.getSlots(); i < slots; i++) {
            ItemStack stack = stacks.getStackInSlot(i);
            if (!stack.isEmpty()) {
               SlotContext context = new SlotContext(entry.getKey(), wearer, i, false, renders.size() > i && (Boolean)renders.get(i));
               sleepc$collect(live, CuriosApi.getAttributeModifiers(context, CuriosApi.getSlotUuid(context), stack));
            }
         }
      }

      if (wearer != null) {
         for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (!stack.isEmpty()) {
               sleepc$collect(live, stack.getAttributeModifiers(slot));
            }
         }
      }

      return live;
   }

   @Unique
   private static void sleepc$collect(Map<String, Set<UUID>> live, Multimap<Attribute, AttributeModifier> modifiers) {
      for (Entry<Attribute, AttributeModifier> entry : modifiers.entries()) {
         if (entry.getKey() instanceof SlotAttribute slot) {
            live.computeIfAbsent(slot.getIdentifier(), key -> new HashSet<>(4)).add(entry.getValue().getId());
         }
      }
   }
}
