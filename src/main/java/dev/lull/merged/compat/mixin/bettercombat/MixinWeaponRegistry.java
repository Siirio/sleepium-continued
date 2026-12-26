package dev.lull.merged.compat.mixin.bettercombat;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.WeaponAttributesCache;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {WeaponRegistry.class},
   remap = false
)
public abstract class MixinWeaponRegistry {
   @Unique
   private static boolean sleepc$carriesOwnAttributes(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.contains("weapon_attributes", 8);
   }

   @Inject(
      method = {"getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void sleepc$cachedByItem(ItemStack stack, CallbackInfoReturnable<WeaponAttributes> cir) {
      if (CompatConfig.bettercombatCacheWeaponAttributes && stack != null && !sleepc$carriesOwnAttributes(stack)) {
         Object cached = WeaponAttributesCache.lookup(stack.getItem());
         if (cached != null) {
            cir.setReturnValue((WeaponAttributes)WeaponAttributesCache.unwrap(cached));
         }
      }
   }

   @Inject(
      method = {"getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$rememberByItem(ItemStack stack, CallbackInfoReturnable<WeaponAttributes> cir) {
      if (CompatConfig.bettercombatCacheWeaponAttributes && stack != null && !sleepc$carriesOwnAttributes(stack)) {
         WeaponAttributesCache.store(stack.getItem(), cir.getReturnValue());
      }
   }

   @Inject(
      method = {"register"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$dropCacheOnRegister(CallbackInfo ci) {
      WeaponAttributesCache.clear();
   }

   @Inject(
      method = {"loadAttributes(Lnet/minecraft/server/packs/resources/ResourceManager;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$dropCacheOnReload(ResourceManager resourceManager, CallbackInfo ci) {
      WeaponAttributesCache.clear();
   }

   @Inject(
      method = {"decodeRegistry(Lnet/minecraft/network/FriendlyByteBuf;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private static void sleepc$dropCacheOnSync(FriendlyByteBuf buffer, CallbackInfo ci) {
      WeaponAttributesCache.clear();
   }
}
