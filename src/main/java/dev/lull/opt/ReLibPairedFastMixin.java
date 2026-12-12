package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Astemir Re-Lib's model batcher writes a model's vertices in bulk into a plain BufferBuilder, but its bloom setup hands
 * it a PairedVertexConsumer (up to two BufferBuilders; often only one is set), and then every vertex goes through seven
 * calls per buffer. Here, when its set halves are plain BufferBuilders in the entity format Re-Lib's bulk writer is laid out for, the batch is written
 * with Re-Lib's own bulk path once into each set buffer: the same bytes in the same order. Gives way when another mod changes
 * BufferBuilder's per-vertex calls (a shader mod extending vertices), since the bulk path does not make those calls.
 */
@Pseudo
@Mixin(targets = "com.astemir.astemirlib.re.client.model.render.pipeline.batcher.QueuedModelVertexBatcher", remap = false)
public abstract class ReLibPairedFastMixin {
    @Inject(method = "flush", at = @At("HEAD"), cancellable = true)
    private void sleep$paired(@Coerce Object ctx, CallbackInfo ci) {
        if (dev.lull.optsupport.ReLibPairedFast.flush(this, ctx)) ci.cancel();
    }

    @Inject(method = "flush", at = @At("RETURN"))
    private void sleep$check(@Coerce Object ctx, CallbackInfo ci) {
        if (dev.lull.optsupport.ReLibPairedFast.VERIFY) dev.lull.optsupport.ReLibPairedFast.compare();
    }
}
