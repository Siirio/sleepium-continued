package dev.lull.opt;

import dev.lull.optsupport.TexturePrebuild;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Part of TexturePrebuildImageMixin: each resource reload starts the workers that decode the listed textures. */
@Mixin(TextureManager.class)
public abstract class TexturePrebuildReloadMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private void sleep$prebuild(PreparableReloadListener.PreparationBarrier barrier, ResourceManager resources, ProfilerFiller prepare,
            ProfilerFiller apply, Executor backgroundExecutor, Executor gameExecutor, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        TexturePrebuild.reload(resources);
    }
}
