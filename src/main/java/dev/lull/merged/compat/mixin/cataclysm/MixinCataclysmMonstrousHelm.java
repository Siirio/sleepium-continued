package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.items.Monstrous_Helm;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Monstrous_Helm.class},
   remap = false
)
public abstract class MixinCataclysmMonstrousHelm {
   @WrapOperation(
      method = {"onArmorTick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45933_(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      require = 0
   )
   private List<Entity> sleepc$scanOnlyWhenBerserk(
      Level level, Entity except, AABB box, Operation<List<Entity>> original, ItemStack stack, Level world, Player player
   ) {
      return !CompatConfig.cataclysmLazyMonstrousHelmScan || player.getMaxHealth() * 1.0F / 2.0F >= player.getHealth() && !player.getCooldowns().isOnCooldown((Item)(Object)this)
         ? (List)original.call(new Object[]{level, except, box})
         : Collections.emptyList();
   }

   @WrapOperation(
      method = {"m_6883_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45933_(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      require = 0
   )
   private List<Entity> sleepc$scanOnlyWhenBerserkInventory(
      Level level, Entity except, AABB box, Operation<List<Entity>> original, ItemStack stack, Level world, Entity holder, int slot, boolean selected
   ) {
      return !(CompatConfig.cataclysmLazyMonstrousHelmScan && holder instanceof Player player)
            || player.getMaxHealth() * 1.0F / 2.0F >= player.getHealth() && !player.getCooldowns().isOnCooldown((Item)(Object)this)
         ? (List)original.call(new Object[]{level, except, box})
         : Collections.emptyList();
   }
}
