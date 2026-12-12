package me.jellysquid.mods.sodium.mixin.extras.bakedbe.renderer.embium;

import com.llamalad7.mixinextras.sugar.Local;
import org.embeddedt.embeddium.extras.bakedbe.chunk.ChunkTaskHolder;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   value = {RenderSectionManager.class},
   remap = false
)
public abstract class RenderSectionManagerMixin {
   @Inject(
      method = {"updateSectionInfo"},
      at = {@At("HEAD")}
   )
   private void embbe$executeChunkTasks(CallbackInfo ci, @Local RenderSection section) {
      ChunkTaskHolder.executeTasks(section.getPosition());
   }
}
