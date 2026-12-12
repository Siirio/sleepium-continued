package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.fastquit.SavingWorlds;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.nio.file.Path;

/** FastQuitMinecraftMixin's guard: opening, creating, editing or deleting a world waits for the saving one. */
@Mixin(LevelStorageSource.class)
public abstract class FastQuitStorageMixin {
    @Inject(method = {"createAccess", "validateAndCreateAccess"}, at = @At("HEAD"))
    private void sleep$afterSaving(String name, CallbackInfoReturnable<?> cir) {
        SavingWorlds.waitForAll();
    }

    // the world still being saved stays in the list (its lock is ours)
    @WrapOperation(method = "lambda$loadLevelSummaries$2(Lnet/minecraft/world/level/storage/LevelStorageSource$LevelDirectory;)Lnet/minecraft/world/level/storage/LevelSummary;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/DirectoryLock;isLocked(Ljava/nio/file/Path;)Z"))
    private boolean sleep$ours(Path world, Operation<Boolean> original) throws IOException {
        return !SavingWorlds.isSaving(world) && original.call(world);
    }
}
