package dev.lull.merged.compat.mixin.netherexp;

import dev.lull.merged.compat.CompatConfig;
import java.util.List;
import net.jadenxgamer.netherexp.registry.item.custom.SanctumCompassItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {SanctumCompassItem.class},
   remap = false
)
public abstract class MixinJneSanctumCompass {
   @Inject(
      method = {"m_6883_"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$skipIdleCompassTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected, CallbackInfo ci) {
      if (CompatConfig.netherexpLeanSanctumCompassTick) {
         if (level.isClientSide) {
            ci.cancel();
         } else {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.getBoolean("IsActive")) {
               ci.cancel();
            }
         }
      }
   }

   @Inject(
      method = {"m_7373_"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$leanCompassTooltip(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag, CallbackInfo ci) {
      if (CompatConfig.netherexpLeanSanctumCompassTooltip && stack.getTag() == null) {
         tooltip.add(Component.empty());
         tooltip.add(Component.translatable("sanctum_compass.to_activate").withStyle(ChatFormatting.BLUE));
         tooltip.add(Component.translatable("item.netherexp.wraithing_flesh").withStyle(ChatFormatting.DARK_PURPLE));
         ci.cancel();
      }
   }
}
