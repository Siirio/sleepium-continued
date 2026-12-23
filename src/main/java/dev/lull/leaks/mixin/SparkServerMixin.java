package dev.lull.leaks.mixin;

import dev.lull.leaks.StaticRefs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** spark's server plugin outlives its server and keeps it. */
@Pseudo
@Mixin(targets = "me.lucko.spark.forge.plugin.ForgeServerSparkPlugin", remap = false)
public abstract class SparkServerMixin {
    @Inject(require = 0, method = "disable", at = @At("TAIL"))
    private void sleep$forgetServer(CallbackInfo ci) throws ReflectiveOperationException {
        for (String field : new String[] {"server", "platform"}) StaticRefs.field(getClass(), field).set(this, null);
    }
}
