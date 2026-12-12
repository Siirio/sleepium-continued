package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.optsupport.BatchedExecutor;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Model and block state files are read in a few long background tasks instead of one task per file: less scheduling
 * overhead while resources load, the same models.
 */
@Mixin(ModelManager.class)
public abstract class ModelParseBatchMixin {
    @WrapOperation(method = "reload", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelManager;loadBlockModels(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<?> sleep$models(ResourceManager resources, Executor executor, Operation<CompletableFuture<?>> original) {
        return original.call(resources, new BatchedExecutor(executor));
    }

    @WrapOperation(method = "reload", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelManager;loadBlockStates(Lnet/minecraft/server/packs/resources/ResourceManager;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<?> sleep$blockStates(ResourceManager resources, Executor executor, Operation<CompletableFuture<?>> original) {
        return original.call(resources, new BatchedExecutor(executor));
    }
}
