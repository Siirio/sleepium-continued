package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.optsupport.FoliagePrepass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Emberlens' pre-pass program made exact for cut-out foliage ({@link FoliagePrepass}). */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.sodium.impl.shader_overrides.IrisChunkProgramOverrides", remap = false)
public abstract class IrisFoliagePrepassMixin {
    @Shadow
    public static boolean prepassSolidNoDepthWrite;

    @Inject(method = "canPrepass", at = @At("HEAD"), cancellable = true)
    private static void sleep$foliage(@Coerce Object pipeline, CallbackInfoReturnable<Boolean> cir) {
        boolean on = FoliagePrepass.decide(pipeline);
        prepassSolidNoDepthWrite = !on;   // only opaque texels are pre-drawn: the main pass must write the rest
        cir.setReturnValue(on);
    }

    /** the pre-pass draws the cut-out layer: its vertex shader, not the solid layer's (a pack may give each its own) */
    @WrapOperation(method = "createPrepassShader", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/pipeline/SodiumTerrainPipeline;getTerrainSolidVertexShaderSource()Ljava/util/Optional;"))
    private Optional<?> sleep$cutoutVertex(@Coerce Object pipeline, Operation<Optional<?>> solid) {
        return Optional.of(FoliagePrepass.source(pipeline, "getTerrainCutoutVertexShaderSource"));
    }

    @ModifyArg(method = "createPrepassShader", index = 2, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lme/jellysquid/mods/sodium/client/gl/shader/GlShader;<init>(Lme/jellysquid/mods/sodium/client/gl/shader/ShaderType;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)V"))
    private String sleep$vertex(String source) {
        return FoliagePrepass.vertex(source);
    }

    @ModifyArg(method = "createPrepassShader", index = 2, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lme/jellysquid/mods/sodium/client/gl/shader/GlShader;<init>(Lme/jellysquid/mods/sodium/client/gl/shader/ShaderType;Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)V"))
    private String sleep$fragment(String source) {
        return FoliagePrepass.fragment(source);
    }
}
