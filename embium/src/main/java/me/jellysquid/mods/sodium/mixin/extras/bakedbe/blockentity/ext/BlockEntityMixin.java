package me.jellysquid.mods.sodium.mixin.extras.bakedbe.blockentity.ext;

import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockEntity.class})
public abstract class BlockEntityMixin implements BlockEntityExt {
   @Unique private RenderModeManager.RenderMode renderMode = RenderModeManager.RenderMode.ENTITY;
   @Unique private RenderModeManager.RenderMode renderModeDelayed = RenderModeManager.RenderMode.TERRAIN;
   @Unique private boolean isSupported = false;
   @Unique private boolean hasSpecialRenderer = false;
   @Unique private long timerStart = 0L;
   @Unique private int timerDuration = 0;
   @Unique private boolean isEnabled = true;
   @Unique private boolean renderBoth = false;
   @Unique private boolean shouldSkipRendering = false;
   @Unique private boolean forceEntity = false;
   @Unique private byte specialKind = 0;

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void embbe$onInit(CallbackInfo ci) {
      BlockEntity be = (BlockEntity)(Object)this;
      if (be instanceof SignBlockEntity) {
         this.specialKind = 1;
      } else if (be instanceof BeaconBlockEntity) {
         this.specialKind = 2;
      } else if (be instanceof CampfireBlockEntity) {
         this.specialKind = 3;
      } else if (be instanceof SpawnerBlockEntity) {
         this.specialKind = 5;
      } else if (be instanceof BrushableBlockEntity) {
         this.specialKind = 7;
      }
   }

   @Override
   public boolean embbe$isSupported() {
      return this.isSupported;
   }

   @Override
   public void embbe$isSupported(boolean bl) {
      if (bl && !this.isSupported && this.renderModeDelayed == RenderModeManager.RenderMode.TERRAIN && !RenderModeManager.canBeTerrain(this)) {
         this.renderModeDelayed = RenderModeManager.RenderMode.ENTITY;
      }

      this.isSupported = bl;
   }

   @Override
   public RenderModeManager.RenderMode embbe$renderMode() {
      return this.renderMode;
   }

   @Override
   public void embbe$renderMode(RenderModeManager.RenderMode mode) {
      if (this.isEnabled) {
         this.renderMode = mode;
      }

      this.renderModeDelayed = mode;
   }

   @Override
   public RenderModeManager.RenderMode embbe$renderModeDelayed() {
      return this.renderModeDelayed;
   }

   @Override
   public void embbe$renderModeDelayed(RenderModeManager.RenderMode mode) {
      this.renderModeDelayed = mode;
   }

   @Override
   public boolean embbe$hasSpecialRenderer() {
      return this.hasSpecialRenderer;
   }

   @Override
   public void embbe$hasSpecialRenderer(boolean bl) {
      this.hasSpecialRenderer = bl;
   }

   @Override
   public boolean embbe$isEnabled() {
      return this.isEnabled;
   }

   @Override
   public void embbe$isEnabled(boolean bl) {
      this.isEnabled = bl;
      if (!this.isEnabled) {
         this.renderMode = RenderModeManager.RenderMode.ENTITY;
      }
   }

   @Override
   public boolean embbe$renderBoth() {
      return this.renderBoth;
   }

   @Override
   public void embbe$renderBoth(boolean bl) {
      this.renderBoth = bl;
   }

   @Override
   public boolean embbe$isTimerFinished() {
      return this.timerStart == 0L
         ? false
         : Minecraft.getInstance().level != null && Minecraft.getInstance().level.getGameTime() - this.timerStart > this.timerDuration;
   }

   @Override
   public void embbe$setTimer(long start, int duration) {
      this.timerStart = start;
      this.timerDuration = duration;
   }

   @Override
   public boolean embbe$shouldSkipRendering() {
      return this.shouldSkipRendering;
   }

   @Override
   public void embbe$shouldSkipRendering(boolean bl) {
      this.shouldSkipRendering = bl;
   }

   @Override
   public void embbe$shouldSkipRenderingAndUpdate(boolean bl) {
      if (bl != this.shouldSkipRendering) {
         this.shouldSkipRendering = bl;
         BlockPos pos = ((BlockEntity)(Object)this).getBlockPos();
         if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getChunkSource() != null) {
            RenderModeManager.setDirty(pos);
         }
      }
   }

   @Override
   public byte embbe$specialKind() {
      return this.specialKind;
   }

   @Override
   public void embbe$specialKind(byte b) {
      this.specialKind = b;
   }

   @Override
   public boolean embbe$forceEntity() {
      return this.forceEntity;
   }

   @Override
   public void embbe$forceEntity(boolean bl) {
      this.forceEntity = bl;
   }
}
