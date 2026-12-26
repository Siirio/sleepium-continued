package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.ferritecore.ModelCaches;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The bake caches start anew with each model reload. When the whole reload is done (not at the end of bakeModels, so it
 * holds however another mod changes the baking, and after a failed reload too), {@code ModelCaches} goes over to holding
 * what is baked later weakly.
 */
@Mixin(ModelManager.class)
public abstract class FerriteModelManagerMixin {
    @Unique private long sleep$generation;

    @Inject(method = "reload", at = @At("HEAD"))
    private void sleep$begin(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        sleep$generation = ModelCaches.begin();
    }

    @ModifyReturnValue(method = "reload", at = @At("RETURN"))
    private CompletableFuture<Void> sleep$end(CompletableFuture<Void> reload) {
        long started = sleep$generation;
        return reload.whenComplete((done, failure) -> ModelCaches.end(started));
    }
}
