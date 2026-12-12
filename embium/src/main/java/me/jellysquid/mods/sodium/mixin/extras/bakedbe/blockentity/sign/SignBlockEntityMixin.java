package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.sign;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SignBlockEntity.class})
public class SignBlockEntityMixin {
   @Inject(
      method = {"<init>(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$renderBoth(true);
      ext.embbe$isSupported(Registry.isSupported("sign", be));
      if (!ext.embbe$isSupported()) {
         ext.embbe$isSupported(Registry.isSupported("hanging_sign", be));
      }
   }
}
