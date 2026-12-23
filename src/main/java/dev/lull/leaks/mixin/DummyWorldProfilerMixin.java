package dev.lull.leaks.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Supplier;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** LowDragLib's stand-in world takes a profiler supplier that holds its maker; the real level's own holds nothing. */
@Pseudo
@Mixin(targets = "com.lowdragmc.lowdraglib.utils.DummyWorld", remap = false)
public abstract class DummyWorldProfilerMixin {
    @ModifyArg(require = 0, method = "<init>", index = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;<init>(Lnet/minecraft/world/level/storage/WritableLevelData;"
                    + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/core/Holder;"
                    + "Ljava/util/function/Supplier;ZZJI)V"))
    private static Supplier<ProfilerFiller> sleep$levelsProfiler(Supplier<ProfilerFiller> profiler,
            @Local(argsOnly = true) Level level) {
        return level.getProfilerSupplier();
    }
}
