package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lull.merged.ferritecore.ModelCaches;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The bake caches live for one model reload. Ended when the whole reload is done, not at the end of bakeModels: that
 * holds however another mod changes the baking (ModernFix bakes most models later), and after a failed reload too.
 */
@Mixin(ModelManager.class)
public abstract class FerriteModelManagerMixin {
    @Inject(method = "reload", at = @At("HEAD"))
    private void sleep$begin(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        ModelCaches.begin();
    }

    @ModifyReturnValue(method = "reload", at = @At("RETURN"))
    private CompletableFuture<Void> sleep$end(CompletableFuture<Void> reload) {
        return reload.whenComplete((done, failure) -> ModelCaches.end());
    }
}
