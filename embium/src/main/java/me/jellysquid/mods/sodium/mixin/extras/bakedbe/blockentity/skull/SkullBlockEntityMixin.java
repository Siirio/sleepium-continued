package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.skull;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.SkullBlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SkullBlockEntity.class})
public abstract class SkullBlockEntityMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void embbe$init(CallbackInfo ci) {
      SkullBlockEntity be = (SkullBlockEntity)(Object)this;
      BlockEntityExt ext = (BlockEntityExt)be;
      if (embbe$isDynamicTexture(be)) {
         ext.embbe$renderMode(RenderModeManager.RenderMode.ENTITY);
      }

      ext.embbe$isSupported(Registry.isSupported("skull", be));
      ext.embbe$hasSpecialRenderer(SkullBlockUtil.hasBuiltInTexture(be));
   }

   @Inject(
      method = {"animation"},
      at = {@At("TAIL")}
   )
   private static void embbe$updateAnimation(Level level, BlockPos pos, BlockState state, SkullBlockEntity entity, CallbackInfo ci) {
      if (!entity.isAnimating && !embbe$isDynamicTexture(entity)) {
         RenderModeManager.setRenderModeDelayed(entity, RenderModeManager.RenderMode.TERRAIN, entity.getBlockPos());
      } else {
         RenderModeManager.setRenderModeDelayed(entity, RenderModeManager.RenderMode.ENTITY, entity.getBlockPos());
      }
   }

   @Inject(
      method = {"setOwner"},
      at = {@At("RETURN")}
   )
   private void embbe$checkProfile(CallbackInfo ci) {
      BlockEntityExt ext = (BlockEntityExt)(Object)this;
      SkullBlockEntity skullBe = (SkullBlockEntity)(Object)this;
      if (embbe$isDynamicTexture(skullBe)) {
         ext.embbe$renderMode(RenderModeManager.RenderMode.ENTITY);
      }

      ext.embbe$hasSpecialRenderer(SkullBlockUtil.hasBuiltInTexture(skullBe));
   }

   @Inject(
      method = {"load"},
      at = {@At("RETURN")}
   )
   private void embbe$checkProfileBis(CallbackInfo ci) {
      BlockEntityExt ext = (BlockEntityExt)(Object)this;
      SkullBlockEntity skullBe = (SkullBlockEntity)(Object)this;
      if (embbe$isDynamicTexture(skullBe)) {
         ext.embbe$renderMode(RenderModeManager.RenderMode.ENTITY);
      }

      ext.embbe$hasSpecialRenderer(SkullBlockUtil.hasBuiltInTexture(skullBe));
   }

   @Unique
   private static boolean embbe$isDynamicTexture(SkullBlockEntity be) {
      return be.getOwnerProfile() != null && !SkullBlockUtil.hasBuiltInTexture(be);
   }
}
