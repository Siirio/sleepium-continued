package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.bed;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BedBlockEntity.class})
public class BedBlockEntityMixin {
   @Inject(
      method = {"<init>(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/item/DyeColor;)V"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$isSupported(Registry.isSupported("bed", be));
   }
}
