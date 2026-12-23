package dev.lull.leaks.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.leaks.ModReleases;
import java.util.Timer;
import java.util.TimerTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** CrashUtils starts a timer per server and never cancels it; it is remembered so that the server's stop can. */
@Pseudo
@Mixin(targets = "com.darkere.crashutils.CrashUtils", remap = false)
public abstract class CrashTimerMixin {
    @WrapOperation(require = 0, method = "setupFtbChunksUnloading",
            at = @At(value = "INVOKE", target = "Ljava/util/Timer;scheduleAtFixedRate(Ljava/util/TimerTask;JJ)V"))
    private void sleep$remember(Timer timer, TimerTask task, long delay, long period, Operation<Void> schedule) {
        ModReleases.timer(timer);
        schedule.call(timer, task, delay, period);
    }
}
