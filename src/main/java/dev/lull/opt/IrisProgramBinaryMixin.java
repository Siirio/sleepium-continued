package dev.lull.opt;

import com.google.common.collect.ImmutableSet;
import dev.lull.optsupport.IrisCaches;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emberlens compiles and links each program of a shader pack when its pipeline is built (a shader link took up to 16 s
 * of one frame in the stutter log). A program already linked for this driver and these sources is loaded from its
 * stored binary instead: no compile, no link, the same program. A driver that refuses the binary gets the compile
 * and link as before and the program stored again.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.program.ProgramBuilder", remap = false)
public abstract class IrisProgramBinaryMixin {
    @Inject(method = "begin", at = @At("HEAD"), cancellable = true)
    private static void sleep$restore(String name, String vertex, String geometry, String fragment, ImmutableSet<Integer> reserved,
            CallbackInfoReturnable<Object> cir) {
        if (!IrisCaches.builderKnown()) return;
        int program = IrisCaches.programRestore(name, vertex, geometry, fragment);
        if (program != 0) cir.setReturnValue(IrisCaches.builderFor(name, program, reserved));
    }

    @Inject(method = "begin", at = @At("RETURN"))
    private static void sleep$store(String name, String vertex, String geometry, String fragment, ImmutableSet<Integer> reserved,
            CallbackInfoReturnable<Object> cir) {
        if (IrisCaches.builderKnown()) IrisCaches.programStore(IrisCaches.programOf(cir.getReturnValue()), name, vertex, geometry, fragment);
    }

    @Inject(method = "beginCompute", at = @At("HEAD"), cancellable = true)
    private static void sleep$restoreCompute(String name, String source, ImmutableSet<Integer> reserved, CallbackInfoReturnable<Object> cir) {
        if (!IrisCaches.builderKnown()) return;
        int program = IrisCaches.programRestore(name, source);
        if (program != 0) cir.setReturnValue(IrisCaches.builderFor(name, program, reserved));
    }

    @Inject(method = "beginCompute", at = @At("RETURN"))
    private static void sleep$storeCompute(String name, String source, ImmutableSet<Integer> reserved, CallbackInfoReturnable<Object> cir) {
        if (IrisCaches.builderKnown()) IrisCaches.programStore(IrisCaches.programOf(cir.getReturnValue()), name, source);
    }
}
