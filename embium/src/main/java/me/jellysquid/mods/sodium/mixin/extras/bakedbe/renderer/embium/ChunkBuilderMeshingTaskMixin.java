package me.jellysquid.mods.sodium.mixin.extras.bakedbe.renderer.embium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;
import org.embeddedt.embeddium.extras.bakedbe.util.meshing.SectionMeshingUtil;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import me.jellysquid.mods.sodium.client.world.WorldSlice;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   value = {ChunkBuilderMeshingTask.class},
   remap = false
)
public abstract class ChunkBuilderMeshingTaskMixin {
   @Unique
   private SectionPos sectionPos;

   @WrapOperation(
      method = {"execute"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;",
         remap = true
      )}
   )
   private RenderShape embbe$getRenderShape(
      BlockState state,
      Operation<RenderShape> original,
      @Share("be") LocalRef<BlockEntity> beRef,
      @Local WorldSlice slice,
      @Local(ordinal = 0) MutableBlockPos pos
   ) {
      RenderShape renderShape = (RenderShape)original.call(new Object[]{state});
      if (state.hasBlockEntity()) {
         if (this.sectionPos == null) {
            this.sectionPos = SectionPos.of(pos);
         }

         BlockEntity be = slice.getBlockEntity(pos);
         beRef.set(be);
         return SectionMeshingUtil.getCorrectedRenderShape(state, be, this.sectionPos, renderShape);
      } else {
         return renderShape;
      }
   }

   @WrapOperation(
      method = {"execute"},
      at = {@At(
         value = "INVOKE",
         target = "Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer;renderModel(Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderContext;Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildBuffers;)V"
      )}
   )
   public void embbe$wrapRenderModel(
      BlockRenderer instance, BlockRenderContext ctx, ChunkBuildBuffers buffers, Operation<Void> original, @Share("be") LocalRef<BlockEntity> beRef
   ) {
      BakedModel model = SectionMeshingUtil.getCorrectedModel(ctx.state(), (BlockEntity)beRef.get(), ctx.model());
      BlockPos origin = new BlockPos((int)ctx.origin().x(), (int)ctx.origin().y(), (int)ctx.origin().z());
      ctx.update(ctx.pos(), origin, ctx.state(), model, ctx.seed(), ctx.modelData(), ctx.renderLayer());
      original.call(new Object[]{instance, ctx, buffers});
   }

   @WrapOperation(
      method = {"execute"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;",
         remap = true
      )}
   )
   private BlockEntityRenderer<?> embbe$wrapShouldRender(BlockEntityRenderDispatcher instance, BlockEntity be, Operation<BlockEntityRenderer<?>> original) {
      BlockEntityExt ext = (BlockEntityExt)be;
      return ext == null
            || !ext.embbe$isEnabled()
            || (ext.embbe$forceEntity() || !ext.embbe$isSupported() || ext.embbe$renderModeDelayed() == RenderModeManager.RenderMode.ENTITY || ext.embbe$renderBoth())
               && !ext.embbe$shouldSkipRendering()
         ? (BlockEntityRenderer)original.call(new Object[]{instance, be})
         : null;
   }
}
