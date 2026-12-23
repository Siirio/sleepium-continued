package dev.lull.nat.mixin;

import dev.lull.nat.DensityColumn;
import dev.lull.nat.DensityVerify;
import dev.lull.nat.GamePrograms;
import dev.lull.nat.NativeStats;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A slice column of an interpolator, its whole density tree, in one native call ({@link DensityColumn}). With
 * -Dlab.native.density.verify=N the first N such fills are vanilla's own and the native answer is compared afterwards
 * ({@link DensityVerify}).
 */
@Mixin(NoiseChunk.NoiseInterpolator.class)
public abstract class NoiseColumnMixin {
    @Shadow @Final NoiseChunk this$0;
    @Shadow @Final private DensityFunction noiseFiller;

    @Unique private DensityColumn sleep$column;
    @Unique private boolean sleep$compiled;
    /** this fill is a verified one: vanilla's body runs and {@link #sleep$verified} compares */
    @Unique private boolean sleep$verify;

    @Inject(method = "fillArray", at = @At("HEAD"), cancellable = true)
    private void sleep$column(double[] array, DensityFunction.ContextProvider provider, CallbackInfo ci) {
        // only the slice provider's points are known to be a column
        if (provider != ((NoiseChunkAccessor) this$0).sleep$sliceProvider()) return;
        if (!sleep$compiled) {
            sleep$column = DensityColumn.compile(noiseFiller, this$0.getBlender() == Blender.empty(), GamePrograms.INSTANCE,
                    GamePrograms::changed, NativeStats::refused);
            if (sleep$column != null) NativeStats.compiled(sleep$column);
            sleep$compiled = true;
        }
        if (sleep$column != null) {
            if (DensityVerify.take()) {
                sleep$verify = true;
                return;
            }
            sleep$column.fill(array, provider);
            ci.cancel();
        }
    }

    @Inject(method = "fillArray", at = @At("RETURN"))
    private void sleep$verified(double[] array, DensityFunction.ContextProvider provider, CallbackInfo ci) {
        if (!sleep$verify) return;
        sleep$verify = false;
        double[] answer = new double[array.length];
        sleep$column.fill(answer, provider);
        DensityVerify.compare(((NoiseChunkAccessor) this$0).sleep$interpolators().indexOf((Object) this), array, answer, sleep$column);
    }
}
