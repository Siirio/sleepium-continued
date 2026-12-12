package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.decoratedpot;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity.Decorations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({DecoratedPotBlockEntity.class})
public abstract class DecoratedPotBlockEntityMixin {
   @Shadow
   private Decorations decorations;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void init(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      ext.embbe$isSupported(Registry.isSupported("decorated_pot", be));
      this.embbe$updatePot();
   }

   @Inject(
      method = {"load"},
      at = {@At("RETURN")}
   )
   public void embbe$load(CallbackInfo ci) {
      this.embbe$updatePot();
   }

   @Inject(
      method = {"setFromItem"},
      at = {@At("RETURN")}
   )
   public void embbe$fromItem(CallbackInfo ci) {
      this.embbe$updatePot();
   }

   @Unique
   private void embbe$updatePot() {
      DecoratedPotBlockEntity be = (DecoratedPotBlockEntity)(Object)this;
      if (be.hasLevel()) {
         BlockEntityExt ext = (BlockEntityExt)be;
         if (!this.decorations.equals(Decorations.EMPTY)) {
            ext.embbe$hasSpecialRenderer(true);
         } else {
            ext.embbe$hasSpecialRenderer(false);
         }
      }
   }
}
